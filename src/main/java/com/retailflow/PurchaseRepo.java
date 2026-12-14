package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PurchaseRepo extends JpaRepository<Purchase,Long> {
 List<Purchase> findByTenantIdOrderByCreatedAtDesc(Long tenantId);
 Optional<Purchase> findByIdAndTenantId(Long id,Long tenantId);
 List<Purchase> findByTenantIdAndSupplierIdOrderByCreatedAtDesc(Long tenantId,Long supplierId);
}
