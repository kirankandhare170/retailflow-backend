package com.retailflow;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="suppliers", uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","phone"}))
public class Supplier {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String name;
 public String contactPerson;
 @Column(nullable=false) public String phone;
 public String email, gstin;
 @Column(length=1000) public String address;
 @Transient public java.math.BigDecimal totalPurchases=java.math.BigDecimal.ZERO;
 public boolean active=true;
 public Instant createdAt=Instant.now();
}
