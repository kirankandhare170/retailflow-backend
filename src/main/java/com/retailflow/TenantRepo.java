package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface TenantRepo extends JpaRepository<Tenant,Long> { Optional<Tenant> findBySlug(String slug); }
