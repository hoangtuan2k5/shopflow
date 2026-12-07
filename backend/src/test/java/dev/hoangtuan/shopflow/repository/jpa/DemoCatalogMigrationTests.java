package dev.hoangtuan.shopflow.repository.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
    properties =
        "spring.datasource.url=jdbc:h2:mem:demo_catalog;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
class DemoCatalogMigrationTests {

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void enrichesDemoCatalogWithoutInventingStock() {
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE", Integer.class))
        .isEqualTo(40);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.inventory_items WHERE on_hand_stock > 0",
                Integer.class))
        .isEqualTo(36);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE category IS NOT NULL", Integer.class))
        .isEqualTo(40);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE name LIKE '[Demo]%' AND description LIKE '%demo%'",
                Integer.class))
        .isEqualTo(4);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.inventory_items i JOIN shopflow.products p ON p.id = i.product_id WHERE p.name LIKE '[Demo]%' AND i.on_hand_stock > 0",
                Integer.class))
        .isZero();
  }

  @Test
  @org.springframework.transaction.annotation.Transactional
  void migrationPreservesEditedDescriptionsAndCategories() {
    jdbcTemplate.update(
        "UPDATE shopflow.products SET description = 'Mô tả của shop', category = 'Loại của shop' WHERE name = 'Giá đỡ laptop nhôm'");
    var migration =
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
            new org.springframework.core.io.ClassPathResource(
                "db/migration/V12__enrich_demo_catalog.sql"));
    migration.execute(jdbcTemplate.getDataSource());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT description FROM shopflow.products WHERE name = 'Giá đỡ laptop nhôm'",
                String.class))
        .isEqualTo("Mô tả của shop");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT category FROM shopflow.products WHERE name = 'Giá đỡ laptop nhôm'",
                String.class))
        .isEqualTo("Loại của shop");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE name LIKE '[Demo]%'", Integer.class))
        .isEqualTo(4);
  }

  @Test
  @org.springframework.transaction.annotation.Transactional
  void enrichesMatchingLiveProductButPreservesSubsequentEdits() {
    String name = "Lõi lọc HEPA và khử mùi Winix Filter H – 116130 cho 5500-2 và AM80";
    String original =
        "Lõi lọc HEPA và khử mùi Winix Filter H – 116130, phụ kiện thay thế cho máy lọc không khí. Dòng máy được hãng liệt kê tương thích: 5500-2 và AM80. Lớp lọc HEPA hỗ trợ giữ bụi và các hạt lơ lửng khi không khí đi qua vật liệu lọc. Vật liệu carbon hỗ trợ xử lý mùi trong không khí; hiệu quả phụ thuộc mức sử dụng và môi trường. Trước khi đặt, đối chiếu mã lõi và model trên tem máy; không chọn lõi chỉ dựa vào hình dáng. Tháo bao bảo vệ trước khi lắp, vệ sinh hoặc thay từng lớp theo hướng dẫn riêng của model.";
    jdbcTemplate.update(
        "INSERT INTO shopflow.products(id, name, description, price, active) VALUES (110, ?, ?, 1, TRUE)",
        name,
        original);
    var migration =
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
            new org.springframework.core.io.ClassPathResource(
                "db/migration/V13__enrich_existing_catalog.sql"));
    migration.execute(jdbcTemplate.getDataSource());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT description FROM shopflow.products WHERE id = 110", String.class))
        .startsWith(original)
        .contains("mã máy");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT category FROM shopflow.products WHERE id = 110", String.class))
        .isEqualTo("Màng lọc không khí");
    jdbcTemplate.update(
        "UPDATE shopflow.products SET description = 'Đã chỉnh sửa', category = 'Loại riêng' WHERE id = 110");
    migration.execute(jdbcTemplate.getDataSource());
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT description FROM shopflow.products WHERE id = 110", String.class))
        .isEqualTo("Đã chỉnh sửa");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT category FROM shopflow.products WHERE id = 110", String.class))
        .isEqualTo("Loại riêng");
  }
}
