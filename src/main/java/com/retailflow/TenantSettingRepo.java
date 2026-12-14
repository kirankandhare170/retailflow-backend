package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TenantSettingRepo extends JpaRepository<TenantSetting,Long> {
 Optional<TenantSetting> findByTenantIdAndSettingKey(Long tenantId,String key);
}
