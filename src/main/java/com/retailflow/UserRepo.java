package com.retailflow;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface UserRepo extends JpaRepository<User,Long> {
 Optional<User> findByTenantIdAndEmail(Long t,String email);
 List<User> findByTenantIdOrderByFullNameAsc(Long t);
 List<User> findByTenantIdAndRoleNotOrderByFullNameAsc(Long t,String role);
 Optional<User> findByIdAndTenantId(Long id,Long t);
}
