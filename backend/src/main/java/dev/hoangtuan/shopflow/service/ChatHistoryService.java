package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.chat.ChatHistoryDto;
import dev.hoangtuan.shopflow.repository.jdbc.ChatHistoryRepository;
import dev.hoangtuan.shopflow.repository.jdbc.ChatHistoryRepository.ConversationRow;
import dev.hoangtuan.shopflow.repository.jdbc.ChatHistoryRepository.MessageRow;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ChatHistoryService {
  private static final Logger log = LoggerFactory.getLogger(ChatHistoryService.class);
  private static final Pattern SAFE_CONVERSATION_ID = Pattern.compile("[a-zA-Z0-9_-]{8,64}");
  private static final DateTimeFormatter FILE_TIME =
      DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
  private static final DateTimeFormatter READABLE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
  private static final int EXPORT_LIMIT = 500;

  private final ChatHistoryRepository repository;
  private final JsonMapper json;

  public ChatHistoryService(ChatHistoryRepository repository, JsonMapper json) {
    this.repository = repository;
    this.json = json;
  }

  public String normalizeConversationId(String raw) {
    if (raw != null) {
      String trimmed = raw.trim();
      if (SAFE_CONVERSATION_ID.matcher(trimmed).matches()) {
        return trimmed;
      }
    }
    return java.util.UUID.randomUUID().toString();
  }

  public void recordTurn(
      String conversationId,
      Long userId,
      String question,
      String reply,
      String replySource,
      List<Long> productIds,
      String status,
      String errorCode) {
    try {
      String cid = normalizeConversationId(conversationId);
      repository.ensureConversation(cid, userId);
      repository.saveMessage(cid, "user", question, "USER", null, "COMPLETED", null);
      String joinedIds =
          productIds == null || productIds.isEmpty()
              ? null
              : productIds.stream().map(String::valueOf).collect(Collectors.joining(","));
      repository.saveMessage(
          cid, "assistant", reply == null ? "" : reply, replySource, joinedIds, status, errorCode);
      repository.touchConversation(cid);
    } catch (RuntimeException e) {
      // Never break the customer chat reply because history persistence failed.
      log.warn(
          "Failed to persist chat history turn for conversation {}: {}",
          conversationId,
          e.getMessage());
    }
  }

  public ChatHistoryDto.ConversationPage list(String query, int limit, int offset) {
    if (limit < 1 || limit > 100 || offset < 0) {
      throw new IllegalArgumentException("limit must be between 1 and 100 and offset must be >= 0");
    }
    int total = repository.countConversations(query);
    List<ConversationRow> rows = repository.findConversations(query, limit, offset);
    Map<String, List<MessageRow>> messages =
        repository.findMessagesByConversationIds(rows.stream().map(ConversationRow::id).toList());
    var items =
        rows.stream()
            .map(row -> toSummary(row, messages.getOrDefault(row.id(), List.of())))
            .toList();
    return new ChatHistoryDto.ConversationPage(items, total, limit, offset);
  }

  public ChatHistoryDto.ConversationDetail detail(String conversationId) {
    ConversationRow row = repository.findConversation(conversationId);
    if (row == null) {
      throw new NoSuchElementException("Conversation not found");
    }
    List<MessageRow> messages = repository.findMessagesByConversation(conversationId);
    return toDetail(row, messages);
  }

  public ExportFile export(String format, String conversationId) {
    String normalized = format == null ? "md" : format.trim().toLowerCase(Locale.ROOT);
    if (!List.of("json", "csv", "md").contains(normalized)) {
      throw new IllegalArgumentException("format must be json, csv, or md");
    }
    List<ChatHistoryDto.ConversationDetail> conversations;
    String prefix;
    if (conversationId != null && !conversationId.isBlank()) {
      conversations = List.of(detail(conversationId.trim()));
      prefix = "shopflow-chat-" + conversationId.trim().replaceAll("[^a-zA-Z0-9_-]", "");
    } else {
      List<ConversationRow> rows = repository.findConversations(null, EXPORT_LIMIT, 0);
      Map<String, List<MessageRow>> messages =
          repository.findMessagesByConversationIds(rows.stream().map(ConversationRow::id).toList());
      conversations =
          rows.stream()
              .map(row -> toDetail(row, messages.getOrDefault(row.id(), List.of())))
              .toList();
      prefix = "shopflow-chat-history-" + FILE_TIME.format(Instant.now());
    }
    return switch (normalized) {
      case "json" ->
          new ExportFile(
              prefix + ".json",
              "application/json; charset=UTF-8",
              json.writerWithDefaultPrettyPrinter()
                  .writeValueAsString(conversations)
                  .getBytes(StandardCharsets.UTF_8));
      case "csv" ->
          new ExportFile(
              prefix + ".csv",
              "text/csv; charset=UTF-8",
              renderCsv(conversations).getBytes(StandardCharsets.UTF_8));
      default ->
          new ExportFile(
              prefix + ".md",
              "text/markdown; charset=UTF-8",
              renderMarkdown(conversations).getBytes(StandardCharsets.UTF_8));
    };
  }

  private ChatHistoryDto.ConversationSummary toSummary(
      ConversationRow row, List<MessageRow> messages) {
    String lastQuestion = "";
    String lastReplyPreview = "";
    boolean hasError = false;
    for (MessageRow message : messages) {
      if ("user".equals(message.role())) {
        lastQuestion = preview(message.content(), 140);
      } else {
        lastReplyPreview =
            "FAILED".equals(message.status())
                ? "[Lỗi: "
                    + (message.errorCode() == null ? "UNAVAILABLE" : message.errorCode())
                    + "]"
                : preview(message.content(), 160);
      }
      if ("FAILED".equals(message.status())) {
        hasError = true;
      }
    }
    return new ChatHistoryDto.ConversationSummary(
        row.id(),
        row.userId(),
        row.username(),
        row.displayName(),
        messages.size(),
        lastQuestion,
        lastReplyPreview,
        hasError,
        row.createdAt(),
        row.updatedAt());
  }

  private ChatHistoryDto.ConversationDetail toDetail(
      ConversationRow row, List<MessageRow> messages) {
    return new ChatHistoryDto.ConversationDetail(
        row.id(),
        row.userId(),
        row.username(),
        row.displayName(),
        row.createdAt(),
        row.updatedAt(),
        messages.stream()
            .map(
                m ->
                    new ChatHistoryDto.MessageItem(
                        m.id(),
                        m.role(),
                        m.content(),
                        m.replySource(),
                        parseProductIds(m.productIds()),
                        m.status(),
                        m.errorCode(),
                        m.createdAt()))
            .toList());
  }

  private List<Long> parseProductIds(String raw) {
    if (raw == null || raw.isBlank()) return List.of();
    return Arrays.stream(raw.split(","))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .map(Long::parseLong)
        .toList();
  }

  private String preview(String text, int max) {
    if (text == null) return "";
    String clean = text.replaceAll("\\s+", " ").trim();
    return clean.length() <= max ? clean : clean.substring(0, max - 1) + "…";
  }

  private String renderCsv(List<ChatHistoryDto.ConversationDetail> conversations) {
    // Prefix UTF-8 BOM so Excel opens Vietnamese text cleanly.
    var out = new StringBuilder("\uFEFF");
    out.append(
        "conversation_id,user,role,source,status,error_code,product_ids,created_at,content\n");
    for (var conv : conversations) {
      String userLabel = formatUser(conv.displayName(), conv.username());
      for (var msg : conv.messages()) {
        out.append(csv(conv.id()))
            .append(',')
            .append(csv(userLabel))
            .append(',')
            .append(csv(msg.role()))
            .append(',')
            .append(csv(msg.replySource()))
            .append(',')
            .append(csv(msg.status()))
            .append(',')
            .append(csv(msg.errorCode()))
            .append(',')
            .append(
                csv(
                    msg.productIds().stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(";"))))
            .append(',')
            .append(csv(msg.createdAt() == null ? "" : READABLE_TIME.format(msg.createdAt())))
            .append(',')
            .append(csv(msg.content()))
            .append('\n');
      }
    }
    return out.toString();
  }

  private String renderMarkdown(List<ChatHistoryDto.ConversationDetail> conversations) {
    var out = new StringBuilder();
    out.append("# ShopFlow Chat History Export\n\n");
    out.append("Exported at: ").append(READABLE_TIME.format(Instant.now())).append(" (UTC+7)\n");
    out.append("Conversations: ").append(conversations.size()).append("\n\n");
    for (var conv : conversations) {
      out.append("---\n\n");
      out.append("## Conversation `").append(conv.id()).append("`\n\n");
      out.append("- User: ").append(formatUser(conv.displayName(), conv.username())).append('\n');
      out.append("- Updated: ")
          .append(conv.updatedAt() == null ? "" : READABLE_TIME.format(conv.updatedAt()))
          .append("\n\n");
      for (var msg : conv.messages()) {
        String speaker =
            "user".equals(msg.role()) ? "Customer" : "Assistant (" + msg.replySource() + ")";
        String time = msg.createdAt() == null ? "" : READABLE_TIME.format(msg.createdAt());
        out.append("### ").append(speaker).append(" — ").append(time);
        if ("FAILED".equals(msg.status())) {
          out.append(" [FAILED: ")
              .append(msg.errorCode() == null ? "UNAVAILABLE" : msg.errorCode())
              .append(']');
        }
        out.append("\n\n");
        if (!msg.content().isBlank()) {
          out.append(msg.content()).append("\n\n");
        }
        if (!msg.productIds().isEmpty()) {
          out.append("Suggested product IDs: ")
              .append(
                  msg.productIds().stream().map(String::valueOf).collect(Collectors.joining(", ")))
              .append("\n\n");
        }
      }
    }
    return out.toString();
  }

  private String formatUser(String displayName, String username) {
    if (displayName != null && !displayName.isBlank()) {
      return username == null || username.isBlank()
          ? displayName
          : displayName + " (" + username + ")";
    }
    return username == null || username.isBlank() ? "Guest" : username;
  }

  private String csv(String value) {
    if (value == null) return "";
    String safe = neutralizeCsvFormula(value).replace("\"", "\"\"");
    return "\"" + safe + "\"";
  }

  private String neutralizeCsvFormula(String value) {
    if (value.isEmpty()) return value;
    char first = value.charAt(0);
    int i = 0;
    while (i < value.length() && value.charAt(i) == ' ') i++;
    char check = i < value.length() ? value.charAt(i) : first;
    if (first == '\t'
        || first == '\r'
        || check == '='
        || check == '+'
        || check == '-'
        || check == '@') {
      return "'" + value;
    }
    return value;
  }

  public record ExportFile(String filename, String contentType, byte[] bytes) {}
}
