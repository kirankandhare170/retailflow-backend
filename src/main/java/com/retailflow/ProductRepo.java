package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface ProductRepo extends JpaRepository<Product,Long> {
 List<Product> findByTenantIdAndActiveTrueOrderByNameAsc(Long t);
 List<Product> findByTenantId(Long t);
 List<Product> findByTenantIdAndCategoryAndActiveTrue(Long t, String category);
 Optional<Product> findByTenantIdAndBarcodeAndActiveTrue(Long t, String barcode);
 Optional<Product> findByTenantIdAndSkuAndActiveTrue(Long t, String sku);
 boolean existsByTenantIdAndSku(Long tenantId,String sku);
 boolean existsByTenantIdAndSkuAndIdNot(Long tenantId,String sku,Long id);
 Optional<Product> findByIdAndTenantId(Long id, Long t);
 @Modifying @Query("update Product p set p.stock = p.stock - ?3 where p.id = ?1 and p.tenantId = ?2 and p.stock >= ?3")
 int take(Long id, Long t, int qty);
 @Modifying @Query("update Product p set p.stock = p.stock + ?3 where p.id = ?1 and p.tenantId = ?2")
 int restore(Long id, Long t, int qty);
}
