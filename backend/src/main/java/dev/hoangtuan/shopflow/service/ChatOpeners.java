package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.chat.ChatRequest;
import dev.hoangtuan.shopflow.model.chat.ChatFollowUps;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Provide the neutral sentence shown while the model prepares its reply. */
final class ChatOpeners {
  // Never state stock, prices, suitability or a result: the model may say the opposite next.
  private static final List<String> COMPARE =
      List.of(
          "Dạ, để em so sánh giúp mình nhé.",
          "Dạ, em đang đối chiếu thông tin các mẫu mình hỏi ạ.",
          "Dạ, mình chờ em xem từng mẫu một chút nhé.",
          "Dạ, em xem điểm giống và khác nhau ngay đây ạ.",
          "Dạ, để em đặt thông tin các mẫu cạnh nhau xem thế nào nhé.");
  private static final List<String> BUDGET =
      List.of(
          "Dạ, em đang xem theo mức giá mình đưa ra ạ.",
          "Dạ, để em đối chiếu với ngân sách của mình nhé.",
          "Dạ, em ghi nhận mức giá của mình rồi, để em xem nhé.",
          "Dạ, mình chờ em xem theo khoảng giá này một chút nhé.",
          "Dạ, em xem theo ngân sách của mình ngay đây ạ.");
  private static final List<String> CATEGORY =
      List.of(
          "Dạ, để em xem thông tin về %s giúp mình nhé.",
          "Dạ, em đang xem phần %s đây ạ.",
          "Dạ, mình chờ em xem qua %s một chút nhé.",
          "Dạ, về %s, để em kiểm tra giúp mình ạ.",
          "Dạ, em xem danh sách %s ngay đây ạ.");
  private static final List<String> GENERAL =
      List.of(
          "Dạ, để em xem giúp mình nhé.",
          "Dạ, mình chờ em một chút nhé.",
          "Dạ, em đang xem câu hỏi của mình đây ạ.",
          "Dạ, để em kiểm tra thông tin giúp mình nhé.",
          "Dạ, em nhận được câu hỏi rồi, em xem ngay đây ạ.",
          "Dạ, em xem thông tin cho mình ngay đây ạ.");

  private ChatOpeners() {}

  /** Pick an opener for the question, avoiding those already used in the conversation. */
  static String pick(ChatRequest request, ChatContext context) {
    var options = options(request.question(), context);
    var unused =
        options.stream()
            .filter(o -> request.history().stream().noneMatch(m -> m.content().contains(o)))
            .toList();
    var pool = unused.isEmpty() ? options : unused;
    return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
  }

  static List<String> options(String question, ChatContext context) {
    String text = ChatRules.normalize(question);
    if (text.contains("so sanh")
        || text.contains("khac nhau")
        || text.contains("khac gi")
        || ChatFollowUps.isFollowUp(question)) return COMPARE;
    if (context.hasBudget()) return BUDGET;
    if (context.category() == null) return GENERAL;
    String category = context.category().toLowerCase(Locale.ROOT);
    return CATEGORY.stream().map(o -> o.formatted(category)).toList();
  }
}
