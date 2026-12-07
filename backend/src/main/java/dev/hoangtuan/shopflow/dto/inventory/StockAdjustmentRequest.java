package dev.hoangtuan.shopflow.dto.inventory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(
    @NotNull Integer delta, @NotBlank @Size(max = 500) String reason, @Positive Long sizeId) {
  public StockAdjustmentRequest(Integer delta, String reason) {
    this(delta, reason, null);
  }
}
