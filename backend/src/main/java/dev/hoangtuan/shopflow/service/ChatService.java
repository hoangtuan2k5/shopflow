package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.dto.chat.ChatResponse;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.integration.ai.NineRouterClient;
import dev.hoangtuan.shopflow.model.chat.Candidate;
import dev.hoangtuan.shopflow.model.chat.ChatFollowUps;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Ground model suggestions in active catalog candidates.
 *
 * <p><b>Contract:</b> response products are active, whitelisted and hydrated from the database.
 *
 * <p><b>Non-obvious behavior:</b> free-form prose is model output, not a compatibility guarantee.
 */
@Service
public class ChatService {
  private final CatalogSearch search;
  private final CatalogReader catalog;
  private final NineRouterClient router;
  private final ChatQuotaGuard quota;
  private final String primary;
  private final double scoreFloor;

  public ChatService(
      CatalogSearch search,
      CatalogReader catalog,
      NineRouterClient router,
      ChatQuotaGuard quota,
      @Value("${shopflow.chat.model}") String primary,
      @Value("${shopflow.chat.score-floor}") double scoreFloor) {
    this.search = search;
    this.catalog = catalog;
    this.router = router;
    this.quota = quota;
    this.primary = primary;
    this.scoreFloor = scoreFloor;
  }

  /**
   * Answer a shopping question, passing validated reply text to the caller as it is generated.
   *
   * <p><b>Non-obvious behavior:</b> {@code onText} runs on a worker thread and is never called
   * after this method returns or throws.
   */
  public ChatResponse send(ChatRequest request, Consumer<String> onText) {
    return sendWithMeta(request, onText).response();
  }

  public ChatTurnResult sendWithMeta(ChatRequest request, Consumer<String> onText) {
    long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
    var lock = new Object();
    var open = new boolean[] {true};
    Consumer<String> guarded =
        text -> {
          synchronized (lock) {
            if (!open[0]) throw new ChatUnavailableException();
            onText.accept(text);
          }
        };
    var task = new FutureTask<>(() -> recommend(request, deadline, guarded));
    Thread.startVirtualThread(task);
    try {
      return task.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ChatUnavailableException();
    } catch (TimeoutException e) {
      throw new ChatUnavailableException();
    } catch (ExecutionException e) {
      if (e.getCause() instanceof ChatQuotaGuard.LimitReached limit) throw limit;
      throw new ChatUnavailableException();
    } finally {
      task.cancel(true);
      synchronized (lock) {
        open[0] = false;
      }
    }
  }

  public record ChatTurnResult(ChatResponse response, String replySource) {}

  private ChatTurnResult recommend(ChatRequest request, long deadline, Consumer<String> onText) {
    var categories = catalog.activeCategories();
    var fixed = ChatRules.reply(request.question(), categories);
    if (fixed.isPresent()) {
      return new ChatTurnResult(new ChatResponse(fixed.get(), java.util.List.of()), "RULE");
    }
    var context = ChatContext.from(request, categories);
    if (context.query().isBlank()) {
      return new ChatTurnResult(
          new ChatResponse("Dạ, mình muốn tìm sản phẩm nào khác ạ?", java.util.List.of()), "RULE");
    }
    router.requireKey();
    quota.take();
    var shownIds =
        request.shownProductIds() == null
            ? List.<Long>of()
            : request.shownProductIds().stream().filter(id -> id != null).distinct().toList();
    var focus = ChatFollowUps.focus(request.question(), shownIds);
    boolean focused = false;
    List<ProductDto.Detail> candidates = List.of();
    if (focus.isPresent()) {
      candidates = catalog.findActiveByIds(shownIds, context);
      focused = !shownIds.isEmpty() && candidates.size() == shownIds.size();
    }
    if (!focused) {
      int limit = context.hasBudget() ? 30 : 5;
      remaining(deadline);
      var matches = search.search(context.query(), limit);
      var ids =
          matches.stream()
              .filter(m -> m.score() >= scoreFloor)
              .map(CatalogSearch.Match::productId)
              .distinct()
              .limit(limit)
              .toList();
      candidates = catalog.findActiveByIds(ids, context);
      if (candidates.isEmpty() && (context.hasBudget() || context.category() != null))
        return new ChatTurnResult(noMatch(), "NO_MATCH");
    }
    // The model repeats any amount it sees, so give it the price order instead of prices.
    var selected = candidates;
    var described =
        selected.stream()
            .map(
                p ->
                    new Candidate(
                        p.id(),
                        p.name(),
                        p.description(),
                        p.stockStatus().name(),
                        1
                            + selected.stream()
                                .filter(other -> other.price().compareTo(p.price()) < 0)
                                .count()))
            .toList();
    var timeout = remaining(deadline);
    quota.take();
    // Search and quota failures come first, so they still return their own HTTP status.
    String opener = ChatOpeners.pick(request, context);
    onText.accept(opener + " ");
    ModelReply answer =
        router.generate(
            primary,
            ChatContext.modelRequest(request, focus.isPresent(), focused ? shownIds : List.of()),
            described,
            timeout,
            onText);
    if (answer.reply().isBlank()) {
      if (answer.productIds().isEmpty()) return new ChatTurnResult(noMatch(), "NO_MATCH");
      throw new ChatUnavailableException();
    }
    var allowed = candidates.stream().map(ProductDto.Detail::id).collect(Collectors.toSet());
    var targetId = focused ? focus.map(ChatFollowUps.Focus::targetId).orElse(null) : null;
    var chosen =
        targetId != null
            ? (answer.productIds().isEmpty() ? List.<Long>of() : List.of(targetId))
            : answer.productIds().stream().filter(allowed::contains).distinct().limit(3).toList();
    var current =
        catalog.findActiveByIds(chosen, context).stream()
            .collect(Collectors.toMap(ProductDto.Detail::id, Function.identity()));
    var products =
        chosen.stream()
            .filter(current::containsKey)
            .map(current::get)
            .map(
                p ->
                    new ProductDto.ListItem(
                        p.id(), p.name(), p.price(), p.stockStatus(), p.imageUrl()))
            .toList();
    remaining(deadline);
    if (products.size() != chosen.size() || (products.isEmpty() && !answer.productIds().isEmpty()))
      return new ChatTurnResult(noMatch(), "NO_MATCH");
    return new ChatTurnResult(new ChatResponse(opener + " " + answer.reply(), products), "AI");
  }

  private ChatResponse noMatch() {
    return new ChatResponse(
        "Dạ, em chưa tìm thấy sản phẩm phù hợp. Mình thử điều chỉnh ngân sách hoặc yêu cầu tìm kiếm nhé.",
        java.util.List.of());
  }

  private Duration remaining(long deadline) {
    long nanos = deadline - System.nanoTime();
    if (nanos <= 0 || Thread.currentThread().isInterrupted()) throw new ChatUnavailableException();
    return Duration.ofNanos(nanos);
  }
}
