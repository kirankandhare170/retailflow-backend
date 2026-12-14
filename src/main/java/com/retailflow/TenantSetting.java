package com.retailflow;
import jakarta.persistence.*;
@Entity @Table(name="tenant_settings", uniqueConstraints=@UniqueConstraint(columnNames={"tenant_id","setting_key"}))
public class TenantSetting {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long tenantId;
 @Column(nullable=false) public String settingKey;
 @Lob public String jsonValue;
}
