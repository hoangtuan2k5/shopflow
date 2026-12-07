package dev.hoangtuan.shopflow.dto.customerreturn;

public record ReturnableItemResponse(
    Long orderItemId,
    Long productId,
    Long sizeId,
    String sizeLabel,
    String productName,
    int quantity,
    int returnedQuantity,
    int returnableQuantity) {
  public ReturnableItemResponse(
      Long orderItemId,
      Long productId,
      String productName,
      int quantity,
      int returnedQuantity,
      int returnableQuantity) {
    this(
        orderItemId,
        productId,
        null,
        null,
        productName,
        quantity,
        returnedQuantity,
        returnableQuantity);
  }
}
