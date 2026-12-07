package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.order.CreateOrderRequest;
import dev.hoangtuan.shopflow.dto.order.OrderResponse;
import dev.hoangtuan.shopflow.exception.order.OrderValidationException;
import dev.hoangtuan.shopflow.model.inventory.StockRequest;
import dev.hoangtuan.shopflow.model.inventory.StockValidationResult;
import dev.hoangtuan.shopflow.model.inventory.ValidatedStockItem;
import dev.hoangtuan.shopflow.model.order.CustomerSnapshot;
import dev.hoangtuan.shopflow.model.order.Order;
import dev.hoangtuan.shopflow.model.order.OrderItem;
import dev.hoangtuan.shopflow.model.order.PaymentMethod;
import dev.hoangtuan.shopflow.model.order.ShippingAddress;
import dev.hoangtuan.shopflow.repository.jdbc.AccountRepository;
import dev.hoangtuan.shopflow.repository.jpa.OrderRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

  private static final BigDecimal MAX_TOTAL_AMOUNT = new BigDecimal("9999999999");

  private final OrderRepository orderRepository;
  private final StockReservationService stockReservationService;
  private final AccountRepository accounts;

  public OrderService(
      OrderRepository orderRepository,
      StockReservationService stockReservationService,
      AccountRepository accounts) {
    this.orderRepository = orderRepository;
    this.stockReservationService = stockReservationService;
    this.accounts = accounts;
  }

  @Transactional
  public OrderResponse createOrder(CreateOrderRequest request, long userId) {
    if (!accounts.lockActiveForCheckout(userId)) {
      throw new org.springframework.security.authentication
          .AuthenticationCredentialsNotFoundException("Sign in required");
    }
    validateRequest(request);

    List<StockRequest> stockRequests =
        request.items().stream()
            .map(item -> new StockRequest(item.productId(), item.sizeId(), item.quantity()))
            .toList();
    StockValidationResult validation = stockReservationService.lockAndValidate(stockRequests);
    if (!validation.isValid()) {
      String message;
      if (!validation.unavailableProductIds().isEmpty()) {
        message = "Product not available";
      } else if (!validation.invalidSizeProductIds().isEmpty()) {
        message = "Invalid product size";
      } else {
        message = "Insufficient stock";
      }
      throw new OrderValidationException(message, validation);
    }

    Map<ItemKey, ValidatedStockItem> productsByKey = new HashMap<>();
    for (ValidatedStockItem item : validation.items()) {
      ensureWholeVndPrice(item);
      productsByKey.put(new ItemKey(item.productId(), item.sizeId()), item);
    }

    BigDecimal totalAmount = BigDecimal.ZERO;
    Order order =
        new Order(
            new CustomerSnapshot(
                request.customer().fullName(),
                request.customer().email(),
                request.customer().phone()),
            new ShippingAddress(
                request.shippingAddress().receiverName(),
                request.shippingAddress().phone(),
                request.shippingAddress().addressLine(),
                request.shippingAddress().district(),
                request.shippingAddress().city()),
            PaymentMethod.CARD,
            BigDecimal.ZERO,
            userId);

    for (CreateOrderRequest.Item requestItem : request.items()) {
      ValidatedStockItem product =
          productsByKey.get(new ItemKey(requestItem.productId(), requestItem.sizeId()));
      BigDecimal lineTotal =
          product.unitPrice().multiply(BigDecimal.valueOf(requestItem.quantity()));
      totalAmount = totalAmount.add(lineTotal);
      if (totalAmount.compareTo(MAX_TOTAL_AMOUNT) > 0) {
        throw new OrderValidationException("Order total exceeds supported maximum");
      }
      order.addItem(
          new OrderItem(
              product.productId(),
              product.sizeId(),
              product.sizeLabel(),
              product.productName(),
              product.unitPrice(),
              requestItem.quantity()));
    }

    order.setTotalAmount(totalAmount);
    Order savedOrder = orderRepository.saveAndFlush(order);
    stockReservationService.reserve(savedOrder.getId(), validation.items());
    return toResponse(savedOrder);
  }

  private void validateRequest(CreateOrderRequest request) {
    if (request == null || request.items() == null || request.items().isEmpty()) {
      throw new OrderValidationException("Order must contain at least one item");
    }
    if (!"CARD".equals(request.paymentMethod())) {
      throw new OrderValidationException("Invalid payment method");
    }

    Map<ItemKey, Boolean> itemKeys = new HashMap<>();
    for (CreateOrderRequest.Item item : request.items()) {
      if (item == null
          || item.productId() == null
          || item.quantity() == null
          || item.quantity() <= 0) {
        throw new OrderValidationException("Invalid item quantity");
      }
      if (itemKeys.put(new ItemKey(item.productId(), item.sizeId()), Boolean.TRUE) != null) {
        throw new OrderValidationException("Duplicate productId in items");
      }
    }
  }

  private record ItemKey(Long productId, Long sizeId) {}

  private void ensureWholeVndPrice(ValidatedStockItem item) {
    if (item.unitPrice().stripTrailingZeros().scale() > 0) {
      throw new OrderValidationException("Product price must be a whole VND amount");
    }
  }

  private OrderResponse toResponse(Order order) {
    List<OrderResponse.Item> items =
        order.getItems().stream()
            .map(
                item ->
                    new OrderResponse.Item(
                        item.getProductId(),
                        item.getSizeId(),
                        item.getSizeLabel(),
                        item.getProductName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))))
            .toList();
    return new OrderResponse(
        order.getId(),
        order.getOrderRef(),
        order.getStatus(),
        order.getDeliveryStatus(),
        order.getPaymentMethod(),
        order.getTotalAmount(),
        new OrderResponse.Customer(
            order.getCustomer().getFullName(),
            order.getCustomer().getEmail(),
            order.getCustomer().getPhone()),
        new OrderResponse.ShippingAddress(
            order.getShippingAddress().getReceiverName(),
            order.getShippingAddress().getPhone(),
            order.getShippingAddress().getAddressLine(),
            order.getShippingAddress().getDistrict(),
            order.getShippingAddress().getCity()),
        items,
        order.getCreatedAt());
  }
}
