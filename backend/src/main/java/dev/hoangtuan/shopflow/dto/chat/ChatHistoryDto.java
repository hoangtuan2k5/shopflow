package dev.hoangtuan.shopflow.dto.chat;

import java.time.Instant;
import java.util.List;

public final class ChatHistoryDto {
  private ChatHistoryDto() {}

  public record ConversationSummary(
      String id,
      Long userId,
      String username,
      String displayName,
      int messageCount,
      String lastQuestion,
      String lastReplyPreview,
      boolean hasError,
      Instant createdAt,
      Instant updatedAt) {}

  public record ConversationPage(
      List<ConversationSummary> items, int total, int limit, int offset) {}

  public record MessageItem(
      Long id,
      String role,
      String content,
      String replySource,
      List<Long> productIds,
      String status,
      String errorCode,
      Instant createdAt) {}

  public record ConversationDetail(
      String id,
      Long userId,
      String username,
      String displayName,
      Instant createdAt,
      Instant updatedAt,
      List<MessageItem> messages) {}
}
