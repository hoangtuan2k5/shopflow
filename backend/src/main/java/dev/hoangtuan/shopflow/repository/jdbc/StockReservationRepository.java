package dev.hoangtuan.shopflow.repository.jdbc;

import dev.hoangtuan.shopflow.model.inventory.ValidatedStockItem;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StockReservationRepository {
  private final JdbcTemplate jdbcTemplate;

  public StockReservationRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public StockRow findAndLock(Long productId, Long sizeId) {
    List<ProductRow> products =
        jdbcTemplate.query(
            """
            SELECT id, name, price, active
            FROM shopflow.products
            WHERE id = ?
            FOR UPDATE
            """,
            (resultSet, rowNumber) ->
                new ProductRow(
                    resultSet.getLong("id"),
                    resultSet.getString("name"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getBoolean("active")),
            productId);
    if (products.isEmpty()) {
      return null;
    }

    ProductRow product = products.getFirst();
    Integer sizeCount =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM shopflow.product_sizes WHERE product_id = ?",
            Integer.class,
            productId);
    boolean hasSizes = sizeCount != null && sizeCount > 0;

    if (hasSizes) {
      if (sizeId == null) {
        return new StockRow(
            product.id(),
            product.name(),
            product.price(),
            product.active(),
            null,
            null,
            false,
            null,
            0);
      }
      List<SizeRow> sizes =
          jdbcTemplate.query(
              """
              SELECT id, label
              FROM shopflow.product_sizes
              WHERE id = ? AND product_id = ?
              FOR UPDATE
              """,
              (rs, rowNumber) -> new SizeRow(rs.getLong("id"), rs.getString("label")),
              sizeId,
              productId);
      if (sizes.isEmpty()) {
        return new StockRow(
            product.id(),
            product.name(),
            product.price(),
            product.active(),
            sizeId,
            null,
            false,
            null,
            0);
      }
      SizeRow size = sizes.getFirst();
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
                      (Integer) resultSet.getObject("on_hand_stock"),
                      (Integer) resultSet.getObject("reserved_stock")),
              sizeId);
      Integer onHandStock = inventory.isEmpty() ? null : inventory.getFirst().onHandStock();
      Integer reservedStock = inventory.isEmpty() ? null : inventory.getFirst().reservedStock();
      return new StockRow(
          product.id(),
          product.name(),
          product.price(),
          product.active(),
          size.id(),
          size.label(),
          true,
          onHandStock,
          reservedStock == null ? 0 : reservedStock);
    }

    if (sizeId != null) {
      return new StockRow(
          product.id(),
          product.name(),
          product.price(),
          product.active(),
          sizeId,
          null,
          false,
          null,
          0);
    }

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
                    (Integer) resultSet.getObject("on_hand_stock"),
                    (Integer) resultSet.getObject("reserved_stock")),
            productId);
    Integer onHandStock = inventory.isEmpty() ? null : inventory.getFirst().onHandStock();
    Integer reservedStock = inventory.isEmpty() ? null : inventory.getFirst().reservedStock();
    return new StockRow(
        product.id(),
        product.name(),
        product.price(),
        product.active(),
        null,
        null,
        true,
        onHandStock,
        reservedStock == null ? 0 : reservedStock);
  }

  public record StockRow(
      Long id,
      String name,
      BigDecimal price,
      boolean active,
      Long sizeId,
      String sizeLabel,
      boolean sizeValid,
      Integer onHandStock,
      Integer reservedStock) {}

  private record ProductRow(Long id, String name, BigDecimal price, boolean active) {}

  private record SizeRow(Long id, String label) {}

  private record InventoryRow(Integer onHandStock, Integer reservedStock) {}

  public record ReleaseItem(Long productId, Long sizeId, int quantity) {}

  public int reserveProduct(ValidatedStockItem item) {
    if (item.sizeId() != null) {
      return jdbcTemplate.update(
          """
          UPDATE shopflow.size_inventory_items
          SET reserved_stock = reserved_stock + ?, updated_at = CURRENT_TIMESTAMP
          WHERE size_id = ? AND reserved_stock + ? <= on_hand_stock
          """,
          item.quantity(),
          item.sizeId(),
          item.quantity());
    }
    return jdbcTemplate.update(
        """
              UPDATE shopflow.inventory_items
              SET reserved_stock = reserved_stock + ?
              WHERE product_id = ? AND reserved_stock + ? <= on_hand_stock
              """,
        item.quantity(),
        item.productId(),
        item.quantity());
  }

  public void recordReservation(Long orderId, ValidatedStockItem item) {
    jdbcTemplate.update(
        """
          INSERT INTO shopflow.stock_movements
              (product_id, size_id, type, quantity, reference_type, reference_id)
          VALUES (?, ?, 'ORDER_RESERVED', ?, 'ORDER', ?)
          """,
        item.productId(),
        item.sizeId(),
        item.quantity(),
        orderId);
  }

  public List<ReleaseItem> findReleaseItems(Long orderId) {
    return jdbcTemplate.query(
        """
            SELECT product_id, size_id, SUM(quantity) AS quantity
            FROM shopflow.order_items
            WHERE order_id = ?
            GROUP BY product_id, size_id
            ORDER BY product_id, size_id
            """,
        (resultSet, rowNumber) ->
            new ReleaseItem(
                resultSet.getLong("product_id"),
                resultSet.getObject("size_id", Long.class),
                resultSet.getInt("quantity")),
        orderId);
  }

  public int releaseProduct(ReleaseItem item) {
    if (item.sizeId() != null) {
      return jdbcTemplate.update(
          """
          UPDATE shopflow.size_inventory_items
          SET reserved_stock = reserved_stock - ?, updated_at = CURRENT_TIMESTAMP
          WHERE size_id = ? AND reserved_stock >= ?
          """,
          item.quantity(),
          item.sizeId(),
          item.quantity());
    }
    return jdbcTemplate.update(
        """
              UPDATE shopflow.inventory_items
              SET reserved_stock = reserved_stock - ?
              WHERE product_id = ? AND reserved_stock >= ?
              """,
        item.quantity(),
        item.productId(),
        item.quantity());
  }

  public void recordRelease(Long orderId, ReleaseItem item) {
    jdbcTemplate.update(
        """
          INSERT INTO shopflow.stock_movements
              (product_id, size_id, type, quantity, reference_type, reference_id)
          VALUES (?, ?, 'PAYMENT_FAILED_RELEASE', ?, 'ORDER', ?)
          """,
        item.productId(),
        item.sizeId(),
        -item.quantity(),
        orderId);
  }
}
