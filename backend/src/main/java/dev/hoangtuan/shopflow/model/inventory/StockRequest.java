package dev.hoangtuan.shopflow.model.inventory;

public record StockRequest(Long productId, Long sizeId, int quantity) {
  public StockRequest(Long productId, int quantity) {
    this(productId, null, quantity);
  }
}
