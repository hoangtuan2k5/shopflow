package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.inventory.InventoryResponse;
import dev.hoangtuan.shopflow.dto.inventory.LowStockThresholdRequest;
import dev.hoangtuan.shopflow.dto.inventory.StockAdjustmentRequest;
import dev.hoangtuan.shopflow.exception.inventory.InventoryConflictException;
import dev.hoangtuan.shopflow.exception.inventory.InventoryNotFoundException;
import dev.hoangtuan.shopflow.exception.inventory.InventoryValidationException;
import dev.hoangtuan.shopflow.repository.jdbc.InventoryRepository;
import dev.hoangtuan.shopflow.repository.jdbc.InventoryRepository.InventoryRow;
import dev.hoangtuan.shopflow.repository.jdbc.InventoryRepository.ProductRow;
import dev.hoangtuan.shopflow.repository.jdbc.InventoryRepository.SizeRow;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

  private final InventoryRepository repository;

  public InventoryService(InventoryRepository repository) {
    this.repository = repository;
  }

  public List<InventoryResponse> getInventory() {
    return repository.findAll().stream()
        .map(
            row ->
                response(
                    row.productId(),
                    row.sizeId(),
                    row.sizeLabel(),
                    row.productName(),
                    row.onHandStock(),
                    row.reservedStock(),
                    row.lowStockThreshold()))
        .toList();
  }

  @Transactional
  public InventoryResponse adjust(Long productId, StockAdjustmentRequest request) {
    if (request.delta() == 0) {
      throw new InventoryValidationException("Delta must not be zero");
    }

    ProductRow product = repository.findProductForUpdate(productId);
    if (product == null) {
      throw new InventoryNotFoundException();
    }

    boolean hasSizes = repository.hasSizes(productId);
    if (hasSizes) {
      if (request.sizeId() == null) {
        throw new InventoryValidationException("sizeId is required for sized product");
      }
      SizeRow size = repository.findSizeForUpdate(productId, request.sizeId());
      if (size == null) {
        throw new InventoryValidationException("Invalid sizeId for product");
      }
      InventoryRow inventory = repository.findSizeInventoryForUpdate(size.id());
      if (inventory == null) {
        if (request.delta() < 0) {
          throw conflict();
        }
        repository.createSizeInventory(size.id());
        inventory = new InventoryRow(0, 0);
      }
      long newOnHand = (long) inventory.onHandStock() + request.delta();
      if (newOnHand < inventory.reservedStock() || newOnHand < 0 || newOnHand > Integer.MAX_VALUE) {
        throw conflict();
      }
      repository.updateSizeStock(size.id(), (int) newOnHand);
      repository.recordAdjustment(productId, size.id(), request.delta(), request.reason().strip());
      return response(
          product.id(),
          size.id(),
          size.label(),
          product.name(),
          (int) newOnHand,
          inventory.reservedStock(),
          product.lowStockThreshold());
    }

    if (request.sizeId() != null) {
      throw new InventoryValidationException("sizeId is not supported for unsized product");
    }

    InventoryRow inventory = repository.findInventoryForUpdate(productId);
    if (inventory == null) {
      if (request.delta() < 0) {
        throw conflict();
      }
      repository.createInventory(productId);
      inventory = new InventoryRow(0, 0);
    }

    long newOnHand = (long) inventory.onHandStock() + request.delta();
    if (newOnHand < inventory.reservedStock() || newOnHand < 0 || newOnHand > Integer.MAX_VALUE) {
      throw conflict();
    }

    repository.updateStock(product.id(), (int) newOnHand);
    repository.recordAdjustment(productId, null, request.delta(), request.reason().strip());

    return response(
        product.id(),
        null,
        null,
        product.name(),
        (int) newOnHand,
        inventory.reservedStock(),
        product.lowStockThreshold());
  }

  @Transactional
  public InventoryResponse updateThreshold(Long productId, LowStockThresholdRequest request) {
    ProductRow product = repository.findProductForUpdate(productId);
    if (product == null) {
      throw new InventoryNotFoundException();
    }

    repository.updateThreshold(productId, request.lowStockThreshold());
    if (repository.hasSizes(productId)) {
      SizeRow firstSize = repository.findFirstSizeForUpdate(productId);
      InventoryRow inventory =
          firstSize == null ? null : repository.findSizeInventoryForUpdate(firstSize.id());
      if (inventory == null) {
        inventory = new InventoryRow(0, 0);
      }
      return response(
          productId,
          firstSize == null ? null : firstSize.id(),
          firstSize == null ? null : firstSize.label(),
          product.name(),
          inventory.onHandStock(),
          inventory.reservedStock(),
          request.lowStockThreshold());
    }

    InventoryRow inventory = repository.findInventoryForUpdate(productId);
    if (inventory == null) {
      inventory = new InventoryRow(0, 0);
    }

    return response(
        productId,
        null,
        null,
        product.name(),
        inventory.onHandStock(),
        inventory.reservedStock(),
        request.lowStockThreshold());
  }

  private InventoryResponse response(
      Long productId,
      Long sizeId,
      String sizeLabel,
      String productName,
      int onHandStock,
      int reservedStock,
      Integer lowStockThreshold) {
    int availableStock = onHandStock - reservedStock;
    return new InventoryResponse(
        productId,
        sizeId,
        sizeLabel,
        productName,
        onHandStock,
        reservedStock,
        availableStock,
        lowStockThreshold,
        lowStockThreshold != null && availableStock <= lowStockThreshold);
  }

  private InventoryConflictException conflict() {
    return new InventoryConflictException("Adjustment violates inventory constraints");
  }
}
