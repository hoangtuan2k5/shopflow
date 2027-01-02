package dev.hoangtuan.shopflow.repository.jdbc;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ChatHistoryRepository {
  private final JdbcTemplate jdbcTemplate;

  public ChatHistoryRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public void ensureConversation(String conversationId, Long userId) {
    Integer existing =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM shopflow.chat_conversations WHERE id = ?",
            Integer.class,
            conversationId);
    if (existing != null && existing > 0) {
      if (userId != null) {
        jdbcTemplate.update(
            "UPDATE shopflow.chat_conversations SET user_id = ?, updated_at = CURRENT_TIMESTAMP"
                + " WHERE id = ? AND user_id IS NULL",
            userId,
            conversationId);
      }
      return;
    }
    try {
      jdbcTemplate.update(
          "INSERT INTO shopflow.chat_conversations (id, user_id, source)"
              + " VALUES (?, ?, 'STOREFRONT')",
          conversationId,
          userId);
    } catch (DuplicateKeyException ignored) {
      // Another concurrent turn created the same conversation first.
    }
  }

  public void saveMessage(
      String conversationId,
      String role,
      String content,
      String replySource,
      String productIds,
      String status,
      String errorCode) {
    jdbcTemplate.update(
        """
        INSERT INTO shopflow.chat_messages
          (conversation_id, role, content, reply_source, product_ids, status, error_code)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        conversationId,
        role,
        content,
        replySource,
        productIds,
        status,
        errorCode);
  }

  public void touchConversation(String conversationId) {
    jdbcTemplate.update(
        "UPDATE shopflow.chat_conversations SET updated_at = CURRENT_TIMESTAMP WHERE id = ?",
        conversationId);
  }

  public int countConversations(String query) {
    String normalized = normalizeQuery(query);
    if (normalized == null) {
      Integer total =
          jdbcTemplate.queryForObject(
              "SELECT COUNT(*) FROM shopflow.chat_conversations", Integer.class);
      return total == null ? 0 : total;
    }
    String like = "%" + normalized + "%";
    Integer total =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(DISTINCT c.id)
            FROM shopflow.chat_conversations c
            LEFT JOIN shopflow.users u ON u.id = c.user_id
            LEFT JOIN shopflow.chat_messages m ON m.conversation_id = c.id
            WHERE LOWER(c.id) LIKE ?
               OR LOWER(COALESCE(u.username, '')) LIKE ?
               OR LOWER(COALESCE(u.display_name, '')) LIKE ?
               OR LOWER(COALESCE(m.content, '')) LIKE ?
            """,
            Integer.class,
            like,
            like,
            like,
            like);
    return total == null ? 0 : total;
  }

  public List<ConversationRow> findConversations(String query, int limit, int offset) {
    String normalized = normalizeQuery(query);
    if (normalized == null) {
      return jdbcTemplate.query(
          """
          SELECT c.id, c.user_id, u.username, u.display_name, c.created_at, c.updated_at
          FROM shopflow.chat_conversations c
          LEFT JOIN shopflow.users u ON u.id = c.user_id
          ORDER BY c.updated_at DESC, c.id DESC
          LIMIT ? OFFSET ?
          """,
          (rs, rowNum) ->
              new ConversationRow(
                  rs.getString("id"),
                  rs.getObject("user_id", Long.class),
                  rs.getString("username"),
                  rs.getString("display_name"),
                  instant(rs.getTimestamp("created_at")),
                  instant(rs.getTimestamp("updated_at"))),
          limit,
          offset);
    }
    String like = "%" + normalized + "%";
    return jdbcTemplate.query(
        """
        SELECT DISTINCT c.id, c.user_id, u.username, u.display_name, c.created_at, c.updated_at
        FROM shopflow.chat_conversations c
        LEFT JOIN shopflow.users u ON u.id = c.user_id
        LEFT JOIN shopflow.chat_messages m ON m.conversation_id = c.id
        WHERE LOWER(c.id) LIKE ?
           OR LOWER(COALESCE(u.username, '')) LIKE ?
           OR LOWER(COALESCE(u.display_name, '')) LIKE ?
           OR LOWER(COALESCE(m.content, '')) LIKE ?
        ORDER BY c.updated_at DESC, c.id DESC
        LIMIT ? OFFSET ?
        """,
        (rs, rowNum) ->
            new ConversationRow(
                rs.getString("id"),
                rs.getObject("user_id", Long.class),
                rs.getString("username"),
                rs.getString("display_name"),
                instant(rs.getTimestamp("created_at")),
                instant(rs.getTimestamp("updated_at"))),
        like,
        like,
        like,
        like,
        limit,
        offset);
  }

  public ConversationRow findConversation(String conversationId) {
    var rows =
        jdbcTemplate.query(
            """
            SELECT c.id, c.user_id, u.username, u.display_name, c.created_at, c.updated_at
            FROM shopflow.chat_conversations c
            LEFT JOIN shopflow.users u ON u.id = c.user_id
            WHERE c.id = ?
            """,
            (rs, rowNum) ->
                new ConversationRow(
                    rs.getString("id"),
                    rs.getObject("user_id", Long.class),
                    rs.getString("username"),
                    rs.getString("display_name"),
                    instant(rs.getTimestamp("created_at")),
                    instant(rs.getTimestamp("updated_at"))),
            conversationId);
    return rows.isEmpty() ? null : rows.getFirst();
  }

  public List<MessageRow> findMessagesByConversation(String conversationId) {
    return jdbcTemplate.query(
        """
        SELECT id, conversation_id, role, content, reply_source, product_ids, status, error_code, created_at
        FROM shopflow.chat_messages
        WHERE conversation_id = ?
        ORDER BY created_at ASC, id ASC
        """,
        (rs, rowNum) ->
            new MessageRow(
                rs.getLong("id"),
                rs.getString("conversation_id"),
                rs.getString("role"),
                rs.getString("content"),
                rs.getString("reply_source"),
                rs.getString("product_ids"),
                rs.getString("status"),
                rs.getString("error_code"),
                instant(rs.getTimestamp("created_at"))),
        conversationId);
  }

  public Map<String, List<MessageRow>> findMessagesByConversationIds(List<String> conversationIds) {
    if (conversationIds.isEmpty()) return Map.of();
    var placeholders = String.join(",", conversationIds.stream().map(ignored -> "?").toList());
    var grouped = new LinkedHashMap<String, List<MessageRow>>();
    for (String id : conversationIds) grouped.put(id, new ArrayList<>());
    jdbcTemplate.query(
        """
        SELECT id, conversation_id, role, content, reply_source, product_ids, status, error_code, created_at
        FROM shopflow.chat_messages
        WHERE conversation_id IN (%s)
        ORDER BY created_at ASC, id ASC
        """
            .formatted(placeholders),
        rs -> {
          String cid = rs.getString("conversation_id");
          grouped
              .computeIfAbsent(cid, ignored -> new ArrayList<>())
              .add(
                  new MessageRow(
                      rs.getLong("id"),
                      cid,
                      rs.getString("role"),
                      rs.getString("content"),
                      rs.getString("reply_source"),
                      rs.getString("product_ids"),
                      rs.getString("status"),
                      rs.getString("error_code"),
                      instant(rs.getTimestamp("created_at"))));
        },
        conversationIds.toArray());
    return grouped;
  }

  private String normalizeQuery(String query) {
    if (query == null) return null;
    String trimmed = query.trim().toLowerCase(Locale.ROOT);
    return trimmed.isEmpty() ? null : trimmed;
  }

  private Instant instant(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toInstant();
  }

  public record ConversationRow(
      String id,
      Long userId,
      String username,
      String displayName,
      Instant createdAt,
      Instant updatedAt) {}

  public record MessageRow(
      Long id,
      String conversationId,
      String role,
      String content,
      String replySource,
      String productIds,
      String status,
      String errorCode,
      Instant createdAt) {}
}
