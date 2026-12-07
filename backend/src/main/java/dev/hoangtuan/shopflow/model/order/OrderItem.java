package dev.hoangtuan.shopflow.model.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items", schema = "shopflow")
public class OrderItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "order_id", nullable = false)
  private Order order;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "size_id")
  private Long sizeId;

  @Column(name = "size_label", length = 50)
  private String sizeLabel;

  @Column(name = "product_name", nullable = false, length = 255)
  private String productName;

  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  private BigDecimal unitPrice;

  @Column(name = "quantity", nullable = false)
  private int quantity;

  protected OrderItem() {}

  public OrderItem(Long productId, String productName, BigDecimal unitPrice, int quantity) {
    this(productId, null, null, productName, unitPrice, quantity);
  }

  public OrderItem(
      Long productId,
      Long sizeId,
      String sizeLabel,
      String productName,
      BigDecimal unitPrice,
      int quantity) {
    this.productId = productId;
    this.sizeId = sizeId;
    this.sizeLabel = sizeLabel;
    this.productName = productName;
    this.unitPrice = unitPrice;
    this.quantity = quantity;
  }

  public Long getId() {
    return id;
  }

  Order getOrder() {
    return order;
  }

  public Long getProductId() {
    return productId;
  }

  public Long getSizeId() {
    return sizeId;
  }

  public String getSizeLabel() {
    return sizeLabel;
  }

  public String getProductName() {
    return productName;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public int getQuantity() {
    return quantity;
  }

  void attachTo(Order order) {
    this.order = order;
  }
}
