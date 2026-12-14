package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SupplierRepo extends JpaRepository<Supplier,Long> {
 List<Supplier> findByTenantIdAndActiveTrueOrderByNameAsc(Long tenantId);
 Optional<Supplier> findByIdAndTenantId(Long id,Long tenantId);
 boolean existsByTenantIdAndPhone(Long tenantId,String phone);
 boolean existsByTenantIdAndPhoneAndIdNot(Long tenantId,String phone,Long id);
}
