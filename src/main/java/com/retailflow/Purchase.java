package com.retailflow;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity @Table(name="purchases")
public class Purchase {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Version public Long version;
 @Column(nullable=false) public Long tenantId;
 public Long supplierId;
 public LocalDate purchaseDate;
 public String paymentStatus="PENDING", status="DRAFT", notes;
 public BigDecimal subtotal=BigDecimal.ZERO, gst=BigDecimal.ZERO, total=BigDecimal.ZERO;
 public Instant createdAt=Instant.now();
 @ElementCollection(fetch=FetchType.EAGER) public List<Line> lines=new ArrayList<>();
 @Transient public int items;
 @Transient public String supplier;
 @Transient public String purchaseNumber;
 @Embeddable public static class Line { public Long productId; public String productName; public int quantity; public BigDecimal costPrice, gstRate; }
}
