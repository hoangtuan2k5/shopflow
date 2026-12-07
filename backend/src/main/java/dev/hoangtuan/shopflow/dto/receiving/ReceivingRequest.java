package dev.hoangtuan.shopflow.dto.receiving;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReceivingRequest(
    @NotNull @Positive Long productId,
    @Positive Long sizeId,
    @NotNull @Positive Integer quantity,
    String supplierName,
    String note) {
  public ReceivingRequest(Long productId, Integer quantity, String supplierName, String note) {
    this(productId, null, quantity, supplierName, note);
  }
}
