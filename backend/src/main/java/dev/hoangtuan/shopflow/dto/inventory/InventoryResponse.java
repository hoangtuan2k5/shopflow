package dev.hoangtuan.shopflow.dto.inventory;

public record InventoryResponse(
    Long productId,
    Long sizeId,
    String sizeLabel,
    String productName,
    int onHandStock,
    int reservedStock,
    int availableStock,
    Integer lowStockThreshold,
    boolean lowStock) {
  public InventoryResponse(
      Long productId,
      String productName,
      int onHandStock,
      int reservedStock,
      int availableStock,
      Integer lowStockThreshold,
      boolean lowStock) {
    this(
        productId,
        null,
        null,
        productName,
        onHandStock,
        reservedStock,
        availableStock,
        lowStockThreshold,
        lowStock);
  }
}
