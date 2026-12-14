package com.retailflow;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="users", uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","email"}))
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String fullName;
 @Column(nullable=false) public String email;
 @Column(nullable=false) public String password;
 @Column(nullable=false) public String role="CASHIER";
 public String phone;
 public String storeName;
 @Column(nullable=false,columnDefinition="boolean default true") public boolean active=true;
 @Column(nullable=false,columnDefinition="timestamp default current_timestamp") public Instant createdAt=Instant.now();
}
