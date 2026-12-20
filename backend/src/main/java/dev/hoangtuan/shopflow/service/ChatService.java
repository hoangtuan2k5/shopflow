package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.dto.chat.ChatResponse;
import dev.hoangtuan.shopflow.exception.chat.ChatUnavailableException;
import dev.hoangtuan.shopflow.integration.ai.NineRouterClient;
import dev.hoangtuan.shopflow.model.chat.ModelReply;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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

  public ChatResponse send(ChatRequest request) {
    long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
    var task = new FutureTask<>(() -> recommend(request, deadline));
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
    }
  }

  private ChatResponse recommend(ChatRequest request, long deadline) {
    var context = ChatContext.from(request, catalog.activeCategories());
    if (context.query().isBlank()) {
      return new ChatResponse("Bạn muốn tìm sản phẩm nào khác?", java.util.List.of());
    }
    router.requireKey();
    quota.take();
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
    var candidates = catalog.findActiveByIds(ids, context);
    if (candidates.isEmpty() && (context.hasBudget() || context.category() != null))
      return noMatch();
    var timeout = remaining(deadline);
    quota.take();
    ModelReply answer =
        router.generate(primary, ChatContext.modelRequest(request), candidates, timeout);
    var allowed = candidates.stream().map(ProductDto.Detail::id).collect(Collectors.toSet());
    var chosen =
        answer.productIds().stream().filter(allowed::contains).distinct().limit(3).toList();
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
      return noMatch();
    return new ChatResponse(answer.reply(), products);
  }

  private ChatResponse noMatch() {
    return new ChatResponse(
        "Chưa tìm thấy sản phẩm phù hợp. Bạn có thể điều chỉnh ngân sách hoặc yêu cầu tìm kiếm không?",
        java.util.List.of());
  }

  private Duration remaining(long deadline) {
    long nanos = deadline - System.nanoTime();
    if (nanos <= 0 || Thread.currentThread().isInterrupted()) throw new ChatUnavailableException();
    return Duration.ofNanos(nanos);
  }
}
