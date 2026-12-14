package com.retailflow;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="stores", uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","code"}))
public class Store {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String name;
 public String code, phone, email, address;
 @Column(nullable=false) public boolean active=true;
 public Instant createdAt=Instant.now();
}
