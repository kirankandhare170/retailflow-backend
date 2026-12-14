package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StockAdjustmentRepo extends JpaRepository<StockAdjustment,Long>{List<StockAdjustment> findByTenantIdOrderByCreatedAtDesc(Long tenantId);}
