package dev.hoangtuan.shopflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.hoangtuan.shopflow.TestcontainersConfiguration;
import dev.hoangtuan.shopflow.dto.order.CreateOrderRequest;
import dev.hoangtuan.shopflow.dto.order.OrderResponse;
import dev.hoangtuan.shopflow.exception.order.OrderValidationException;
import dev.hoangtuan.shopflow.model.inventory.InsufficientStock;
import dev.hoangtuan.shopflow.model.order.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ActiveProfiles("test")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(
    properties = "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect")
class OrderConcurrencyTests {

  @Autowired private JdbcTemplate jdbcTemplate;

  @Autowired private OrderService orderService;

  @BeforeEach
  @AfterEach
  void cleanDatabase() {
    jdbcTemplate.update("DELETE FROM shopflow.stock_movements");
    jdbcTemplate.update("DELETE FROM shopflow.payments");
    jdbcTemplate.update("DELETE FROM shopflow.order_items");
    jdbcTemplate.update("DELETE FROM shopflow.orders");
    jdbcTemplate.update("DELETE FROM shopflow.size_inventory_items");
    jdbcTemplate.update("DELETE FROM shopflow.product_sizes");
    jdbcTemplate.update("DELETE FROM shopflow.inventory_items");
    jdbcTemplate.update("DELETE FROM shopflow.products");
  }

  @Test
  void onlyOneConcurrentOrderCanReserveTheLastUnitOfASize() throws Exception {
    long productId = insertProduct("Sized shirt", "100000");
    jdbcTemplate.update(
        "INSERT INTO shopflow.product_sizes (product_id, label) VALUES (?, 'M')", productId);
    long sizeId =
        jdbcTemplate.queryForObject("SELECT MAX(id) FROM shopflow.product_sizes", Long.class);
    jdbcTemplate.update(
        "INSERT INTO shopflow.size_inventory_items (size_id, on_hand_stock, reserved_stock) VALUES (?, 1, 0)",
        sizeId);
    CreateOrderRequest request =
        new CreateOrderRequest(
            new CreateOrderRequest.Customer("Guest", "guest@example.com", "0900000000"),
            new CreateOrderRequest.ShippingAddress(
                "Guest", "0900000000", "1 Main Street", "District 1", "Ho Chi Minh"),
            "CARD",
            List.of(new CreateOrderRequest.Item(productId, sizeId, 1)));
    CyclicBarrier start = new CyclicBarrier(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      Future<OrderResponse> first = submit(executor, start, request, 1L);
      Future<OrderResponse> second = submit(executor, start, request, 3L);
      int successes = 0;
      int insufficient = 0;
      for (Future<OrderResponse> result : List.of(first, second)) {
        try {
          result.get(15, TimeUnit.SECONDS);
          successes++;
        } catch (ExecutionException exception) {
          assertThat(exception.getCause()).isInstanceOf(OrderValidationException.class);
          OrderValidationException validation = (OrderValidationException) exception.getCause();
          assertThat(validation.getInsufficientItems())
              .containsExactly(new InsufficientStock(productId, sizeId, 1, 0));
          insufficient++;
        }
      }
      assertThat(successes).isEqualTo(1);
      assertThat(insufficient).isEqualTo(1);
      assertThat(
              jdbcTemplate.queryForObject(
                  "SELECT reserved_stock FROM shopflow.size_inventory_items WHERE size_id = ?",
                  Integer.class,
                  sizeId))
          .isEqualTo(1);
    } finally {
      executor.shutdownNow();
      assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    }
  }

  @Test
  void devSizedSeedDoesNotResetStockOrConvertExistingUnsizedInventory() {
    long oldProduct = insertProduct("[DEV] Áo thun cơ bản", "199000");
    insertInventory(oldProduct, 7, 2);
    runSizedSeed();
    Long sizeId =
        jdbcTemplate.queryForObject(
            "SELECT s.id FROM shopflow.product_sizes s JOIN shopflow.products p ON p.id = s.product_id "
                + "WHERE p.name = '[DEV] Áo polo cổ bẻ' AND s.label = 'M'",
            Long.class);
    jdbcTemplate.update(
        "UPDATE shopflow.size_inventory_items SET on_hand_stock = 3 WHERE size_id = ?", sizeId);
    runSizedSeed();
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shopflow.product_sizes WHERE product_id = ?",
                Integer.class,
                oldProduct))
        .isZero();
    assertThat(onHandStock(oldProduct)).isEqualTo(7);
    assertThat(reservedStock(oldProduct)).isEqualTo(2);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT on_hand_stock FROM shopflow.size_inventory_items WHERE size_id = ?",
                Integer.class,
                sizeId))
        .isEqualTo(3);
  }

  private void runSizedSeed() {
    jdbcTemplate.execute(
        (org.springframework.jdbc.core.ConnectionCallback<Void>)
            connection -> {
              connection.setSchema("shopflow");
              ScriptUtils.executeSqlScript(
                  connection, new ClassPathResource("db/dev/R__seed_sized_catalog.sql"));
              return null;
            });
  }

  @Test
  void onlyOneConcurrentOrderCanReserveTheLastUnit() throws Exception {
    long productId = insertProduct("Last unit", "19990000");
    insertInventory(productId, 1, 0);

    CreateOrderRequest request = requestFor(productId);
    CyclicBarrier start = new CyclicBarrier(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    try {
      Future<OrderResponse> first = submit(executor, start, request, 1L);
      Future<OrderResponse> second = submit(executor, start, request, 3L);

      int successfulOrders = 0;
      int insufficientOrders = 0;
      for (Future<OrderResponse> result : List.of(first, second)) {
        try {
          OrderResponse response = result.get(15, TimeUnit.SECONDS);
          successfulOrders++;
          assertThat(response.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
          assertThat(response.totalAmount()).isEqualByComparingTo("19990000");
        } catch (ExecutionException exception) {
          Throwable cause = exception.getCause();
          assertThat(cause).isInstanceOf(OrderValidationException.class);
          OrderValidationException validationException = (OrderValidationException) cause;
          assertThat(validationException.getInsufficientItems())
              .containsExactly(new InsufficientStock(productId, 1, 0));
          insufficientOrders++;
        }
      }

      assertThat(successfulOrders).isEqualTo(1);
      assertThat(insufficientOrders).isEqualTo(1);
      assertThat(reservedStock(productId)).isEqualTo(1);
      assertThat(onHandStock(productId)).isEqualTo(1);
      assertThat(countRows("shopflow.orders")).isEqualTo(1);
      assertThat(countRows("shopflow.order_items")).isEqualTo(1);
      assertThat(countRows("shopflow.stock_movements")).isEqualTo(1);
    } finally {
      executor.shutdownNow();
      assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    }
  }

  private Future<OrderResponse> submit(
      ExecutorService executor, CyclicBarrier start, CreateOrderRequest request, long userId) {
    return executor.submit(
        () -> {
          start.await(15, TimeUnit.SECONDS);
          return orderService.createOrder(request, userId);
        });
  }

  private CreateOrderRequest requestFor(long productId) {
    return new CreateOrderRequest(
        new CreateOrderRequest.Customer("Guest", "guest@example.com", "0900000000"),
        new CreateOrderRequest.ShippingAddress(
            "Guest", "0900000000", "1 Main Street", "District 1", "Ho Chi Minh"),
        "CARD",
        List.of(new CreateOrderRequest.Item(productId, 1)));
  }

  private long insertProduct(String name, String price) {
    jdbcTemplate.update(
        "INSERT INTO shopflow.products (name, price, active) VALUES (?, ?, ?)",
        name,
        new BigDecimal(price),
        true);
    return jdbcTemplate.queryForObject("SELECT MAX(id) FROM shopflow.products", Long.class);
  }

  private void insertInventory(long productId, int onHandStock, int reservedStock) {
    jdbcTemplate.update(
        "INSERT INTO shopflow.inventory_items (product_id, on_hand_stock, reserved_stock) VALUES (?, ?, ?)",
        productId,
        onHandStock,
        reservedStock);
  }

  private int onHandStock(long productId) {
    return jdbcTemplate.queryForObject(
        "SELECT on_hand_stock FROM shopflow.inventory_items WHERE product_id = ?",
        Integer.class,
        productId);
  }

  private int reservedStock(long productId) {
    return jdbcTemplate.queryForObject(
        "SELECT reserved_stock FROM shopflow.inventory_items WHERE product_id = ?",
        Integer.class,
        productId);
  }

  private int countRows(String table) {
    return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
  }
}
