package dev.hoangtuan.shopflow.dto.delivery;

public record DeliveryItemResponse(
    Long productId, Long sizeId, String sizeLabel, String productName, int quantity) {
  public DeliveryItemResponse(Long productId, String productName, int quantity) {
    this(productId, null, null, productName, quantity);
  }
}
