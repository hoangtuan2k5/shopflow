package dev.hoangtuan.shopflow.repository.jpa;

import dev.hoangtuan.shopflow.model.catalog.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

  @Query(
      value =
          "SELECT DISTINCT category FROM shopflow.products WHERE active = TRUE AND category IS NOT NULL",
      nativeQuery = true)
  List<String> activeCategories();

  String STOCK_STATUS_SQL =
      """
      CASE
        WHEN EXISTS (SELECT 1 FROM shopflow.product_sizes ps WHERE ps.product_id = p.id) THEN
          CASE
            WHEN EXISTS (
              SELECT 1
              FROM shopflow.product_sizes ps
              JOIN shopflow.size_inventory_items si ON si.size_id = ps.id
              WHERE ps.product_id = p.id
                AND si.on_hand_stock - si.reserved_stock > 0
            ) THEN 'IN_STOCK'
            ELSE 'OUT_OF_STOCK'
          END
        WHEN COALESCE(i.on_hand_stock - i.reserved_stock, 0) > 0 THEN 'IN_STOCK'
        ELSE 'OUT_OF_STOCK'
      END
      """;

  @Query(
      value =
          """
          SELECT p.id, p.name, p.description, p.price, p.image_key, p.category,
          """
              + STOCK_STATUS_SQL
              + """
                 AS stock_status
          FROM shopflow.products p
          LEFT JOIN shopflow.inventory_items i ON i.product_id = p.id
          WHERE p.active = TRUE
            AND (:after = 0 OR p.id < :after)
            AND LOWER(p.name) LIKE :pattern ESCAPE '!'
            AND (CAST(:minPrice AS NUMERIC) IS NULL OR p.price >= CAST(:minPrice AS NUMERIC))
            AND (CAST(:maxPrice AS NUMERIC) IS NULL OR p.price <= CAST(:maxPrice AS NUMERIC))
          ORDER BY p.id DESC
          """,
      nativeQuery = true)
  List<ProductView> findActivePage(
      @Param("after") long after,
      @Param("pattern") String pattern,
      @Param("minPrice") BigDecimal minPrice,
      @Param("maxPrice") BigDecimal maxPrice,
      Pageable pageable);

  @Query(
      value =
          """
          SELECT p.id, p.name, p.description, p.price, p.image_key, p.category,
          """
              + STOCK_STATUS_SQL
              + """
                 AS stock_status
          FROM shopflow.products p
          LEFT JOIN shopflow.inventory_items i ON i.product_id = p.id
          WHERE p.id = :id AND p.active = TRUE
          """,
      nativeQuery = true)
  Optional<ProductView> findActiveById(@Param("id") Long id);

  @Query(
      value =
          """
      SELECT p.id, p.name, p.description, p.price, p.image_key, p.category,
      """
              + STOCK_STATUS_SQL
              + """
             AS stock_status
      FROM shopflow.products p LEFT JOIN shopflow.inventory_items i ON i.product_id = p.id
      WHERE p.id IN (:ids) AND p.active = TRUE
      """,
      nativeQuery = true)
  List<ProductView> findActiveByIds(@Param("ids") List<Long> ids);

  @Query(
      value =
          """
          SELECT p.id, p.name, p.description, p.price, p.image_key, p.category,
          """
              + STOCK_STATUS_SQL
              + """
                 AS stock_status
          FROM shopflow.products p
          LEFT JOIN shopflow.inventory_items i ON i.product_id = p.id
          WHERE p.active = TRUE
            AND p.category = :category
            AND p.id <> :excludeId
          ORDER BY p.id
          """,
      nativeQuery = true)
  List<ProductView> findRelatedActiveByCategory(
      @Param("category") String category, @Param("excludeId") Long excludeId, Pageable pageable);

  @Query(
      value =
          """
          SELECT ps.id, ps.label,
                 GREATEST(0, COALESCE(si.on_hand_stock, 0) - COALESCE(si.reserved_stock, 0)) AS available_quantity
          FROM shopflow.product_sizes ps
          LEFT JOIN shopflow.size_inventory_items si ON si.size_id = ps.id
          WHERE ps.product_id = :productId
          ORDER BY ps.sort_order, ps.id
          """,
      nativeQuery = true)
  List<SizeView> findSizesByProductId(@Param("productId") Long productId);

  @Query(
      value =
          """
          SELECT image_key
          FROM shopflow.product_images
          WHERE product_id = :productId
          ORDER BY sort_order, id
          """,
      nativeQuery = true)
  List<String> findImageKeysByProductId(@Param("productId") Long productId);

  @Query(
      value = "SELECT * FROM shopflow.products WHERE id = :id AND active = TRUE FOR UPDATE",
      nativeQuery = true)
  Optional<Product> findActiveForUpdate(@Param("id") Long id);

  interface ProductView {
    String getImageKey();

    String getCategory();

    Long getId();

    String getName();

    String getDescription();

    BigDecimal getPrice();

    String getStockStatus();
  }

  interface SizeView {
    Long getId();

    String getLabel();

    int getAvailableQuantity();
  }
}
