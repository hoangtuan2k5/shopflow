package dev.hoangtuan.shopflow.repository.jdbc;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogIndexStateRepository {
  private final JdbcTemplate jdbcTemplate;

  public CatalogIndexStateRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public SettingsRow findSettings() {
    var rows =
        jdbcTemplate.query(
            """
            SELECT interval_days, product_change_threshold, last_indexed_at, next_run_at,
                   last_indexed_hashes, pending_product_changes, updated_at
            FROM shopflow.catalog_index_settings
            WHERE id = 1
            """,
            (rs, rowNum) ->
                new SettingsRow(
                    rs.getObject("interval_days", Integer.class),
                    rs.getObject("product_change_threshold", Integer.class),
                    instant(rs.getTimestamp("last_indexed_at")),
                    instant(rs.getTimestamp("next_run_at")),
                    rs.getString("last_indexed_hashes"),
                    rs.getInt("pending_product_changes"),
                    instant(rs.getTimestamp("updated_at"))));
    if (rows.isEmpty()) {
      jdbcTemplate.update(
          "INSERT INTO shopflow.catalog_index_settings (id, pending_product_changes) VALUES (1, 0)");
      return new SettingsRow(null, null, null, null, null, 0, Instant.now());
    }
    return rows.getFirst();
  }

  public void saveSchedule(
      Integer intervalDays, Integer productChangeThreshold, Instant nextRunAt) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_settings
        SET interval_days = ?, product_change_threshold = ?, next_run_at = ?, updated_at = CURRENT_TIMESTAMP
        WHERE id = 1
        """,
        intervalDays,
        productChangeThreshold,
        timestamp(nextRunAt));
  }

  public void updatePendingChanges(int pendingChanges) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_settings
        SET pending_product_changes = ?, updated_at = CURRENT_TIMESTAMP
        WHERE id = 1
        """,
        Math.max(0, pendingChanges));
  }

  public void recordSuccessfulIndex(Instant lastIndexedAt, Instant nextRunAt, String hashesJson) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_settings
        SET last_indexed_at = ?, next_run_at = ?, last_indexed_hashes = ?,
            pending_product_changes = 0, updated_at = CURRENT_TIMESTAMP
        WHERE id = 1
        """,
        timestamp(lastIndexedAt),
        timestamp(nextRunAt),
        hashesJson);
  }

  public long createRun(String triggerType, int totalProducts, int dimensions, String currentStep) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
        connection -> {
          var statement =
              connection.prepareStatement(
                  """
                  INSERT INTO shopflow.catalog_index_runs
                    (trigger_type, status, total_products, processed_products, dimensions, current_step)
                  VALUES (?, 'RUNNING', ?, 0, ?, ?)
                  """,
                  new String[] {"id"});
          statement.setString(1, triggerType);
          statement.setInt(2, totalProducts);
          statement.setInt(3, dimensions);
          statement.setString(4, currentStep);
          return statement;
        },
        keyHolder);
    Number id = keyHolder.getKey();
    if (id == null) {
      throw new IllegalStateException("Catalog index run was not created");
    }
    return id.longValue();
  }

  public void updateRunProgress(
      long runId,
      int totalProducts,
      int processedProducts,
      String currentStep,
      String currentProductName) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_runs
        SET total_products = ?, processed_products = ?, current_step = ?, current_product_name = ?
        WHERE id = ?
        """,
        totalProducts,
        processedProducts,
        currentStep,
        currentProductName,
        runId);
  }

  public void completeRun(
      long runId, int totalProducts, int indexedCount, int removedCount, int dimensions) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_runs
        SET status = 'COMPLETED', total_products = ?, processed_products = ?,
            indexed_count = ?, removed_count = ?, dimensions = ?,
            current_step = 'COMPLETED', current_product_name = NULL, finished_at = CURRENT_TIMESTAMP
        WHERE id = ?
        """,
        totalProducts,
        totalProducts,
        indexedCount,
        removedCount,
        dimensions,
        runId);
  }

  public void failRun(long runId, String errorMessage) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_runs
        SET status = 'FAILED', current_step = 'FAILED', current_product_name = NULL,
            error_message = ?, finished_at = CURRENT_TIMESTAMP
        WHERE id = ?
        """,
        errorMessage,
        runId);
  }

  public void markStaleRunningRunsFailed() {
    jdbcTemplate.update(
        """
        UPDATE shopflow.catalog_index_runs
        SET status = 'FAILED', current_step = 'FAILED', current_product_name = NULL,
            error_message = 'Server restarted before indexing completed',
            finished_at = CURRENT_TIMESTAMP
        WHERE status = 'RUNNING'
        """);
  }

  public RunRow findRunById(long runId) {
    var rows =
        jdbcTemplate.query(
            """
            SELECT id, trigger_type, status, total_products, processed_products,
                   indexed_count, removed_count, dimensions, current_step,
                   current_product_name, error_message, started_at, finished_at
            FROM shopflow.catalog_index_runs
            WHERE id = ?
            """,
            (rs, rowNum) -> mapRun(rs),
            runId);
    return rows.isEmpty() ? null : rows.getFirst();
  }

  public List<RunRow> findRecentRuns(int limit) {
    return jdbcTemplate.query(
        """
        SELECT id, trigger_type, status, total_products, processed_products,
               indexed_count, removed_count, dimensions, current_step,
               current_product_name, error_message, started_at, finished_at
        FROM shopflow.catalog_index_runs
        ORDER BY started_at DESC, id DESC
        LIMIT ?
        """,
        (rs, rowNum) -> mapRun(rs),
        limit);
  }

  private RunRow mapRun(java.sql.ResultSet rs) throws java.sql.SQLException {
    return new RunRow(
        rs.getLong("id"),
        rs.getString("trigger_type"),
        rs.getString("status"),
        rs.getInt("total_products"),
        rs.getInt("processed_products"),
        rs.getInt("indexed_count"),
        rs.getInt("removed_count"),
        rs.getInt("dimensions"),
        rs.getString("current_step"),
        rs.getString("current_product_name"),
        rs.getString("error_message"),
        instant(rs.getTimestamp("started_at")),
        instant(rs.getTimestamp("finished_at")));
  }

  private Instant instant(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toInstant();
  }

  private Timestamp timestamp(Instant instant) {
    return instant == null ? null : Timestamp.from(instant);
  }

  public record SettingsRow(
      Integer intervalDays,
      Integer productChangeThreshold,
      Instant lastIndexedAt,
      Instant nextRunAt,
      String lastIndexedHashes,
      int pendingProductChanges,
      Instant updatedAt) {}

  public record RunRow(
      Long id,
      String triggerType,
      String status,
      int totalProducts,
      int processedProducts,
      int indexedCount,
      int removedCount,
      int dimensions,
      String currentStep,
      String currentProductName,
      String errorMessage,
      Instant startedAt,
      Instant finishedAt) {}
}
