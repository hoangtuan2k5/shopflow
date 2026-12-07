package dev.hoangtuan.shopflow.repository.jdbc;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InventoryRepository {
  private final JdbcTemplate jdbcTemplate;

  public InventoryRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<InventorySnapshot> findAll() {
    return jdbcTemplate.query(
        """
        SELECT p.id AS product_id,
               CAST(NULL AS BIGINT) AS size_id,
               CAST(NULL AS VARCHAR) AS size_label,
               p.name AS product_name,
               p.low_stock_threshold,
               COALESCE(i.on_hand_stock, 0) AS on_hand_stock,
               COALESCE(i.reserved_stock, 0) AS reserved_stock,
               0 AS sort_order
        FROM shopflow.products p
        LEFT JOIN shopflow.inventory_items i ON i.product_id = p.id
        WHERE NOT EXISTS (SELECT 1 FROM shopflow.product_sizes ps WHERE ps.product_id = p.id)
        UNION ALL
        SELECT p.id AS product_id,
               ps.id AS size_id,
               ps.label AS size_label,
               p.name AS product_name,
               p.low_stock_threshold,
               COALESCE(si.on_hand_stock, 0) AS on_hand_stock,
               COALESCE(si.reserved_stock, 0) AS reserved_stock,
               ps.sort_order
        FROM shopflow.products p
        JOIN shopflow.product_sizes ps ON ps.product_id = p.id
        LEFT JOIN shopflow.size_inventory_items si ON si.size_id = ps.id
        ORDER BY product_id, sort_order, size_id
        """,
        (resultSet, rowNumber) ->
            new InventorySnapshot(
                resultSet.getLong("product_id"),
                resultSet.getObject("size_id", Long.class),
                resultSet.getString("size_label"),
                resultSet.getString("product_name"),
                resultSet.getInt("on_hand_stock"),
                resultSet.getInt("reserved_stock"),
                resultSet.getObject("low_stock_threshold", Integer.class)));
  }

  public boolean hasSizes(Long productId) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM shopflow.product_sizes WHERE product_id = ?",
            Integer.class,
            productId);
    return count != null && count > 0;
  }

  public SizeRow findSizeForUpdate(Long productId, Long sizeId) {
    List<SizeRow> sizes =
        jdbcTemplate.query(
            "SELECT id, label FROM shopflow.product_sizes WHERE id = ? AND product_id = ? FOR UPDATE",
            (rs, rowNum) -> new SizeRow(rs.getLong("id"), rs.getString("label")),
            sizeId,
            productId);
    return sizes.isEmpty() ? null : sizes.getFirst();
  }

  public SizeRow findFirstSizeForUpdate(Long productId) {
    List<SizeRow> sizes =
        jdbcTemplate.query(
            """
            SELECT id, label
            FROM shopflow.product_sizes
            WHERE product_id = ?
            ORDER BY sort_order, id
            LIMIT 1
            FOR UPDATE
            """,
            (rs, rowNum) -> new SizeRow(rs.getLong("id"), rs.getString("label")),
            productId);
    return sizes.isEmpty() ? null : sizes.getFirst();
  }

  public InventoryRow findSizeInventoryForUpdate(Long sizeId) {
    List<InventoryRow> inventory =
        jdbcTemplate.query(
            """
            SELECT on_hand_stock, reserved_stock
            FROM shopflow.size_inventory_items
            WHERE size_id = ?
            FOR UPDATE
            """,
            (resultSet, rowNumber) ->
                new InventoryRow(
                    resultSet.getInt("on_hand_stock"), resultSet.getInt("reserved_stock")),
            sizeId);
    return inventory.isEmpty() ? null : inventory.getFirst();
  }

  public void createSizeInventory(Long sizeId) {
    jdbcTemplate.update("INSERT INTO shopflow.size_inventory_items (size_id) VALUES (?)", sizeId);
  }

  public void updateSizeStock(Long sizeId, int onHandStock) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.size_inventory_items
        SET on_hand_stock = ?, updated_at = CURRENT_TIMESTAMP
        WHERE size_id = ?
        """,
        onHandStock,
        sizeId);
  }

  public ProductRow findProductForUpdate(Long productId) {
    List<ProductRow> products =
        jdbcTemplate.query(
            "SELECT id, name, low_stock_threshold FROM shopflow.products WHERE id = ? FOR UPDATE",
            (resultSet, rowNumber) ->
                new ProductRow(
                    resultSet.getLong("id"),
                    resultSet.getString("name"),
                    resultSet.getObject("low_stock_threshold", Integer.class)),
            productId);
    return products.isEmpty() ? null : products.getFirst();
  }

  public InventoryRow findInventoryForUpdate(Long productId) {
    List<InventoryRow> inventory =
        jdbcTemplate.query(
            """
            SELECT on_hand_stock, reserved_stock
            FROM shopflow.inventory_items
            WHERE product_id = ?
            FOR UPDATE
            """,
            (resultSet, rowNumber) ->
                new InventoryRow(
                    resultSet.getInt("on_hand_stock"), resultSet.getInt("reserved_stock")),
            productId);
    return inventory.isEmpty() ? null : inventory.getFirst();
  }

  public void createInventory(Long productId) {
    jdbcTemplate.update("INSERT INTO shopflow.inventory_items (product_id) VALUES (?)", productId);
  }

  public void updateStock(Long productId, int onHandStock) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.inventory_items
        SET on_hand_stock = ?, updated_at = CURRENT_TIMESTAMP
        WHERE product_id = ?
        """,
        onHandStock,
        productId);
  }

  public void recordAdjustment(Long productId, Long sizeId, int delta, String note) {
    jdbcTemplate.update(
        """
        INSERT INTO shopflow.stock_movements (product_id, size_id, type, quantity, note)
        VALUES (?, ?, 'MANUAL_ADJUSTMENT', ?, ?)
        """,
        productId,
        sizeId,
        delta,
        note);
  }

  public void updateThreshold(Long productId, Integer threshold) {
    jdbcTemplate.update(
        """
        UPDATE shopflow.products
        SET low_stock_threshold = ?, updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
        """,
        threshold,
        productId);
  }

  public record ProductRow(Long id, String name, Integer lowStockThreshold) {}

  public record SizeRow(Long id, String label) {}

  public record InventoryRow(int onHandStock, int reservedStock) {}

  public record InventorySnapshot(
      Long productId,
      Long sizeId,
      String sizeLabel,
      String productName,
      int onHandStock,
      int reservedStock,
      Integer lowStockThreshold) {}
}
