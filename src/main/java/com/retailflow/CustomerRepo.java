package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CustomerRepo extends JpaRepository<Customer,Long> {
 List<Customer> findByTenantIdAndActiveTrueOrderByNameAsc(Long tenantId);
 Optional<Customer> findByIdAndTenantId(Long id,Long tenantId);
 boolean existsByTenantIdAndPhone(Long tenantId,String phone);
 boolean existsByTenantIdAndPhoneAndIdNot(Long tenantId,String phone,Long id);
}
