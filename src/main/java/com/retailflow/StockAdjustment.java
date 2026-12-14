package com.retailflow;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="stock_adjustments")
public class StockAdjustment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public Long productId;
 public String productName,sku,type,reason;
 @Column(nullable=false) public Integer quantity;
 @Column(length=1000) public String notes;
 @Column(nullable=false) public Instant createdAt=Instant.now();
}
