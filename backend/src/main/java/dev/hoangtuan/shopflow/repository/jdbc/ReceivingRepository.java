package dev.hoangtuan.shopflow.repository.jdbc;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ReceivingRepository {
  private final JdbcTemplate jdbcTemplate;

  public ReceivingRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public ProductRow findProductForUpdate(Long productId) {
    List<ProductRow> products =
        jdbcTemplate.query(
            "SELECT id, name FROM shopflow.products WHERE id = ? FOR UPDATE",
            (resultSet, rowNumber) ->
                new ProductRow(resultSet.getLong("id"), resultSet.getString("name")),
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

  public ReceivingRecord insertReceiving(
      Long productId, Long sizeId, int quantity, String supplierName, String note) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
        connection -> {
          var statement =
              connection.prepareStatement(
                  """
                  INSERT INTO shopflow.receiving_records (product_id, size_id, quantity, supplier_name, note)
                  VALUES (?, ?, ?, ?, ?)
                  """,
                  new String[] {"id"});
          statement.setLong(1, productId);
          statement.setObject(2, sizeId);
          statement.setInt(3, quantity);
          statement.setString(4, supplierName);
          statement.setString(5, note);
          return statement;
        },
        keyHolder);
    Number id = keyHolder.getKey();
    if (id == null) {
      throw new IllegalStateException("Receiving record was not created");
    }

    return jdbcTemplate.queryForObject(
        "SELECT id, created_at FROM shopflow.receiving_records WHERE id = ?",
        (resultSet, rowNumber) ->
            new ReceivingRecord(
                resultSet.getLong("id"), instant(resultSet.getTimestamp("created_at"))),
        id.longValue());
  }

  private Instant instant(Timestamp timestamp) {
    return timestamp.toInstant();
  }

  public record ProductRow(Long id, String name) {}

  public record SizeRow(Long id, String label) {}

  public record InventoryRow(int onHandStock, int reservedStock) {}

  public record ReceivingRecord(Long id, Instant createdAt) {}

  public void createInventory(Long productId) {
    jdbcTemplate.update("INSERT INTO shopflow.inventory_items (product_id) VALUES (?)", productId);
  }

  public void createSizeInventory(Long sizeId) {
    jdbcTemplate.update("INSERT INTO shopflow.size_inventory_items (size_id) VALUES (?)", sizeId);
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

  public void recordReceiving(
      Long productId, Long sizeId, int quantity, Long receivingId, String note) {
    jdbcTemplate.update(
        """
        INSERT INTO shopflow.stock_movements
            (product_id, size_id, type, quantity, reference_type, reference_id, note)
        VALUES (?, ?, 'STOCK_RECEIVED', ?, 'RECEIVING', ?, ?)
        """,
        productId,
        sizeId,
        quantity,
        receivingId,
        note);
  }
}
