package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StoreRepo extends JpaRepository<Store,Long> {
 List<Store> findByTenantIdAndActiveTrueOrderByNameAsc(Long tenantId);
 Optional<Store> findByIdAndTenantId(Long id,Long tenantId);
}
