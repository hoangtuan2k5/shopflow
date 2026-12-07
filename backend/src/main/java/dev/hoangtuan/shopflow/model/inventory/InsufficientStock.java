package dev.hoangtuan.shopflow.model.inventory;

public record InsufficientStock(
    Long productId, Long sizeId, int requestedQuantity, int availableQuantity) {
  public InsufficientStock(Long productId, int requestedQuantity, int availableQuantity) {
    this(productId, null, requestedQuantity, availableQuantity);
  }
}
