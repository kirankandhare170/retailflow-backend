package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface SaleRepo extends JpaRepository<Sale,Long> {
 List<Sale> findByTenantIdOrderByCreatedAtDesc(Long t);
 Optional<Sale> findByIdAndTenantId(Long id, Long t);
 List<Sale> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(Long tenantId, Long customerId);
}
