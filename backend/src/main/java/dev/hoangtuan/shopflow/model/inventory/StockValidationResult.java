package dev.hoangtuan.shopflow.model.inventory;

import java.util.List;

public record StockValidationResult(
    List<Long> unavailableProductIds,
    List<Long> invalidSizeProductIds,
    List<InsufficientStock> insufficientItems,
    List<ValidatedStockItem> items) {

  public StockValidationResult(
      List<Long> unavailableProductIds,
      List<InsufficientStock> insufficientItems,
      List<ValidatedStockItem> items) {
    this(unavailableProductIds, List.of(), insufficientItems, items);
  }

  public StockValidationResult {
    unavailableProductIds = List.copyOf(unavailableProductIds);
    invalidSizeProductIds = List.copyOf(invalidSizeProductIds);
    insufficientItems = List.copyOf(insufficientItems);
    items = List.copyOf(items);
  }

  public boolean isValid() {
    return unavailableProductIds.isEmpty()
        && invalidSizeProductIds.isEmpty()
        && insufficientItems.isEmpty();
  }
}
