package com.retailflow;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
@Entity @Table(uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","sku"}))
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String name, sku;
 public String barcode, category, description;
 public BigDecimal purchasePrice, sellingPrice, gstRate;
 public int stock, minimumStock;
 public boolean active = true;
 @Transient public int openingStock;
}
