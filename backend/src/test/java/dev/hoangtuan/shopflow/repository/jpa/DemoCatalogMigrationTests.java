package dev.hoangtuan.shopflow.repository.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.regex.Pattern;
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

  private static final Pattern MONEY =
      Pattern.compile(
          "(?U)(?<!đánh\\s)\\bgiá\\s*(?:là|khoảng|chỉ|:)?\\s*\\d+(?:[.,]\\d+)*(?:k\\b|\\b)"
              + "|(?<!\\d)\\d{1,3}(?:[.,\\p{Zs}]\\d{3})++(?!\\d|\\s*(?:m[²³]?|cm|mm|kg|g|w|kw|hz|pa|l|rpm|ion|mah|db|µm|um|giờ|phút|ngày|tháng|năm|lần)\\b)"
              + "|(?<!\\d)(?![248](?-i:K)\\b)\\d[\\d\\s.,]*+(?:₫|\\$|(?:đ|đồng|vnd|vnđ|usd|triệu|củ|tr|k|nghìn|ngàn|million|thousand)(?!\\p{L}))"
              + "|(?:\\$|₫|vnd|vnđ|usd)\\s*\\d",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void replacesActiveCatalogWithCuratedAirPurifierLineup() {
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE", Integer.class))
        .isEqualTo(94);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND category = 'Máy lọc không khí'",
                Integer.class))
        .isEqualTo(40);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND category = 'Màng lọc không khí'",
                Integer.class))
        .isEqualTo(42);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND category = 'Cảm biến không khí và độ ẩm'",
                Integer.class))
        .isEqualTo(12);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.inventory_items i JOIN shopflow.products p ON p.id = i.product_id WHERE p.active = TRUE AND i.on_hand_stock > 0",
                Integer.class))
        .isEqualTo(94);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND image_key LIKE 'products/curated/%.jpg'",
                Integer.class))
        .isEqualTo(94);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT product_id) FROM shopflow.product_images pi JOIN shopflow.products p ON p.id = pi.product_id WHERE p.active = TRUE",
                Integer.class))
        .isEqualTo(94);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND image_key IS NOT NULL AND image_key NOT LIKE 'products/curated/%.jpg'",
                Integer.class))
        .isZero();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT MIN(cnt) FROM (SELECT COUNT(*) AS cnt FROM shopflow.product_images pi JOIN shopflow.products p ON p.id = pi.product_id WHERE p.active = TRUE GROUP BY pi.product_id) counts",
                Integer.class))
        .isGreaterThanOrEqualTo(1);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = TRUE AND name LIKE '[Demo]%'",
                Integer.class))
        .isZero();
    // Legacy items are deactivated rather than deleted so historical order FKs remain valid.
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.products WHERE active = FALSE", Integer.class))
        .isEqualTo(40);

    List<String> purifierDescriptions =
        jdbcTemplate.queryForList(
            "SELECT description FROM shopflow.products WHERE active = TRUE AND category = 'Máy lọc không khí'",
            String.class);
    assertThat(purifierDescriptions)
        .hasSize(40)
        .allSatisfy(
            desc ->
                assertThat(desc)
                    .contains(
                        "CADR",
                        "m²",
                        "dB",
                        "Phù hợp nhất:",
                        "Lý do nên mua:",
                        "Điểm cần cân nhắc:"));

    List<String> allDescriptions =
        jdbcTemplate.queryForList(
            "SELECT description FROM shopflow.products WHERE active = TRUE", String.class);
    assertThat(allDescriptions)
        .allSatisfy(
            desc -> assertThat(MONEY.matcher(desc).find()).as("Price in: %s", desc).isFalse());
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
    jdbcTemplate.update("DELETE FROM shopflow.inventory_items WHERE product_id = 110");
    jdbcTemplate.update("DELETE FROM shopflow.products WHERE id = 110");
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
