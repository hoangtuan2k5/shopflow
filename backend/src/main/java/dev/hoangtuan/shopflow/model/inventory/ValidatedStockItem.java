package dev.hoangtuan.shopflow.model.inventory;

import java.math.BigDecimal;

public record ValidatedStockItem(
    Long productId,
    Long sizeId,
    String sizeLabel,
    String productName,
    BigDecimal unitPrice,
    int quantity,
    int availableQuantity) {
  public ValidatedStockItem(
      Long productId,
      String productName,
      BigDecimal unitPrice,
      int quantity,
      int availableQuantity) {
    this(productId, null, null, productName, unitPrice, quantity, availableQuantity);
  }
}
