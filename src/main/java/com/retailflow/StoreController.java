package com.retailflow;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/stores")
public class StoreController {
 private final StoreRepo stores;
 public StoreController(StoreRepo stores){this.stores=stores;}
 private Store find(Auth a,Long id){return stores.findByIdAndTenantId(id,a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Store not found"));}
 @GetMapping public List<Store> list(@AuthenticationPrincipal Auth a){return stores.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId());}
 @GetMapping("/{id}") public Store get(@AuthenticationPrincipal Auth a,@PathVariable Long id){return find(a,id);}
 @PostMapping public ResponseEntity<Store> create(@AuthenticationPrincipal Auth a,@RequestBody Store in){if(in.name==null||in.name.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Store name is required");in.id=null;in.tenantId=a.tenantId();in.active=true;return ResponseEntity.status(201).body(stores.save(in));}
 @PutMapping("/{id}") public Store update(@AuthenticationPrincipal Auth a,@PathVariable Long id,@RequestBody Store in){Store s=find(a,id);if(in.name==null||in.name.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Store name is required");s.name=in.name;s.code=in.code;s.phone=in.phone;s.email=in.email;s.address=in.address;return stores.save(s);}
 @DeleteMapping("/{id}") public Map<String,String> deactivate(@AuthenticationPrincipal Auth a,@PathVariable Long id){Store s=find(a,id);s.active=false;stores.save(s);return Map.of("message","Store deactivated");}
 @PostMapping("/{id}/select") public Map<String,Object> select(@AuthenticationPrincipal Auth a,@PathVariable Long id){Store s=find(a,id);return Map.of("store",s,"message","Active store selected for this session");}
}
