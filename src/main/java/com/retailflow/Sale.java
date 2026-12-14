package com.retailflow;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
@Entity public class Sale {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Version public Long version;
 public Long tenantId, userId, customerId;
 public String customerName;
 public BigDecimal subtotal, gst, total;
 public String paymentMethod, status, razorpayOrderId, razorpayPaymentId;
 public Instant createdAt = Instant.now();
 @ElementCollection(fetch=FetchType.EAGER) public List<Item> items = new ArrayList<>();
 @Embeddable public static class Item {
  public Long productId; public String name, sku; public int quantity;
  public BigDecimal price, gstRate;
 }
}
