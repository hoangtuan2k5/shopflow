package dev.hoangtuan.shopflow.dto.customerreturn;

public record ReturnItemResponse(
    Long orderItemId,
    Long productId,
    Long sizeId,
    String sizeLabel,
    String productName,
    int quantity) {
  public ReturnItemResponse(Long orderItemId, Long productId, String productName, int quantity) {
    this(orderItemId, productId, null, null, productName, quantity);
  }
}
