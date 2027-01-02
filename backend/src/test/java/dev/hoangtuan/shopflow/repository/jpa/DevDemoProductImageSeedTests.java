package dev.hoangtuan.shopflow.repository.jpa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import dev.hoangtuan.shopflow.integration.storage.ProductImageStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ActiveProfiles;
import software.amazon.awssdk.services.s3.S3Client;

@ActiveProfiles("test")
@SpringBootTest(
    properties =
        "spring.datasource.url=jdbc:h2:mem:devimages;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
class DevDemoProductImageSeedTests {

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void devSeedPopulatesExistingSvgImagesWithoutOverwritingUploadedKeys() {
    runDevScript("db/dev/R__seed_catalog.sql");
    runDevScript("db/dev/R__seed_sized_catalog.sql");

    String customProduct = "Giá đỡ laptop nhôm";
    String uploadedKey = "products/1/custom-upload.png";
    jdbcTemplate.update(
        "UPDATE shopflow.products SET image_key = ? WHERE name = ?", uploadedKey, customProduct);

    runDevScript("db/dev/R__update_demo_product_images.sql");
    runDevScript("db/dev/R__update_demo_product_images.sql");

    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT image_key FROM shopflow.products WHERE name = ?",
                String.class,
                customProduct))
        .isEqualTo(uploadedKey);

    jdbcTemplate.update(
        "UPDATE shopflow.products SET image_key = NULL WHERE name = ?", customProduct);
    runDevScript("db/dev/R__update_demo_product_images.sql");

    Integer totalProducts =
        jdbcTemplate.queryForObject("SELECT COUNT(*) FROM shopflow.products", Integer.class);
    Integer missingImages =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM shopflow.products WHERE image_key IS NULL OR image_key = ''",
            Integer.class);
    assertThat(totalProducts).isEqualTo(142);
    assertThat(missingImages).isZero();

    List<String> keys =
        jdbcTemplate.queryForList(
            "SELECT DISTINCT image_key FROM shopflow.products ORDER BY image_key", String.class);
    Path demoDir = Path.of("../frontend/public/demo-images").normalize();
    assertThat(keys).hasSize(138);
    for (String key : keys) {
      assertThat(key).matches(".*\\.(svg|jpg)$");
      assertThat(Files.isRegularFile(demoDir.resolve(key)))
          .as("Missing demo image file %s", key)
          .isTrue();
    }

    List<String> galleryKeys =
        jdbcTemplate.queryForList(
            "SELECT DISTINCT image_key FROM shopflow.product_images ORDER BY image_key",
            String.class);
    assertThat(galleryKeys).hasSizeGreaterThanOrEqualTo(50);
    for (String key : galleryKeys) {
      assertThat(key).endsWith(".jpg");
      assertThat(Files.isRegularFile(demoDir.resolve(key)))
          .as("Missing curated gallery image file %s", key)
          .isTrue();
    }

    ProductImageStorage storage =
        new ProductImageStorage(mock(S3Client.class), "dev-products", "/demo-images");
    assertThat(storage.url("laptop-stand.svg")).isEqualTo("/demo-images/laptop-stand.svg");
  }

  private void runDevScript(String resourcePath) {
    jdbcTemplate.execute(
        (ConnectionCallback<Void>)
            connection -> {
              connection.setSchema("shopflow");
              ScriptUtils.executeSqlScript(connection, new ClassPathResource(resourcePath));
              return null;
            });
  }
}
