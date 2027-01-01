package dev.hoangtuan.shopflow.dto.catalog;

import java.math.BigDecimal;
import java.util.List;

public final class ProductDto {

  private ProductDto() {}

  public record Page(List<ListItem> items, String nextCursor) {}

  public record ListItem(
      Long id, String name, BigDecimal price, StockStatus stockStatus, String imageUrl) {}

  public record SizeOption(Long id, String label, int availableQuantity) {}

  public record Detail(
      Long id,
      String name,
      String description,
      BigDecimal price,
      StockStatus stockStatus,
      String imageUrl,
      List<String> imageUrls,
      List<SizeOption> sizes,
      List<ListItem> relatedProducts) {
    public Detail(
        Long id,
        String name,
        String description,
        BigDecimal price,
        StockStatus stockStatus,
        String imageUrl) {
      this(
          id,
          name,
          description,
          price,
          stockStatus,
          imageUrl,
          imageUrl == null ? List.of() : List.of(imageUrl),
          List.of(),
          List.of());
    }
  }

  public enum StockStatus {
    IN_STOCK,
    OUT_OF_STOCK
  }
}
