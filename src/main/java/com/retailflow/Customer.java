package com.retailflow;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="customers", uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","phone"}))
public class Customer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String name;
 @Column(nullable=false) public String phone;
 public String email;
 @Column(length=1000) public String address;
 @Transient public java.math.BigDecimal totalSpent=java.math.BigDecimal.ZERO;
 @Transient public long totalOrders=0;
 public boolean active=true;
 public Instant createdAt=Instant.now();
}
