package com.retailflow;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/employees")
public class EmployeeController {
 private final UserRepo users; private final StoreRepo stores; private final PasswordEncoder encoder; private final SecureRandom random=new SecureRandom();
 public EmployeeController(UserRepo users,StoreRepo stores,PasswordEncoder encoder){this.users=users;this.stores=stores;this.encoder=encoder;}
 public record EmployeeInput(String name,String email,String phone,String role,String store,String password){}
 public record EmployeeView(Long id,String name,String email,String phone,String role,String store,boolean active){}
 private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
 private String role(String r){return r==null?"CASHIER":r.trim().toUpperCase(Locale.ROOT);}
 private EmployeeView view(User u){return new EmployeeView(u.id,u.fullName,u.email,u.phone,u.role,u.storeName,u.active);}
 private User find(Auth a,Long id){User u=users.findByIdAndTenantId(id,a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found"));if("OWNER".equals(u.role))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found");return u;}
 private void validate(EmployeeInput in){if(in.name()==null||in.name().isBlank()||in.email()==null||!in.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")||in.phone()==null||in.phone().isBlank())throw bad("Name, valid email and phone are required");if(!Set.of("ADMIN","MANAGER","CASHIER").contains(role(in.role())))throw bad("Unsupported employee role");}
 @GetMapping public List<EmployeeView> list(@AuthenticationPrincipal Auth a){return users.findByTenantIdAndRoleNotOrderByFullNameAsc(a.tenantId(),"OWNER").stream().map(this::view).toList();}
 @GetMapping("/{id}") public EmployeeView get(@AuthenticationPrincipal Auth a,@PathVariable Long id){return view(find(a,id));}
 @PostMapping public ResponseEntity<Map<String,Object>> create(@AuthenticationPrincipal Auth a,@RequestBody EmployeeInput in){validate(in);String email=in.email().trim().toLowerCase(Locale.ROOT);if(users.findByTenantIdAndEmail(a.tenantId(),email).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already used in this company");String temp=in.password();if(temp==null||temp.isBlank()){byte[] bytes=new byte[9];random.nextBytes(bytes);temp=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)+"A7!";}if(temp.length()<8)throw bad("Password needs at least 8 characters");User u=new User();u.tenantId=a.tenantId();u.fullName=in.name().trim();u.email=email;u.phone=in.phone();u.role=role(in.role());u.storeName=in.store();u.password=encoder.encode(temp);u.active=true;User saved=users.save(u);return ResponseEntity.status(201).body(Map.of("employee",view(saved),"temporaryPassword",temp));}
 @PutMapping("/{id}") public EmployeeView update(@AuthenticationPrincipal Auth a,@PathVariable Long id,@RequestBody EmployeeInput in){validate(in);User u=find(a,id);String email=in.email().trim().toLowerCase(Locale.ROOT);users.findByTenantIdAndEmail(a.tenantId(),email).filter(x->!x.id.equals(id)).ifPresent(x->{throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already used in this company");});u.fullName=in.name().trim();u.email=email;u.phone=in.phone();u.role=role(in.role());u.storeName=in.store();if(in.password()!=null&&!in.password().isBlank()){if(in.password().length()<8)throw bad("Password needs at least 8 characters");u.password=encoder.encode(in.password());}return view(users.save(u));}
 @PatchMapping("/{id}/role") public EmployeeView updateRole(@AuthenticationPrincipal Auth a,@PathVariable Long id,@RequestBody Map<String,String> body){String r=role(body.get("role"));if(!Set.of("ADMIN","MANAGER","CASHIER").contains(r))throw bad("Unsupported employee role");User u=find(a,id);u.role=r;return view(users.save(u));}
 @DeleteMapping("/{id}") public Map<String,String> deactivate(@AuthenticationPrincipal Auth a,@PathVariable Long id){User u=find(a,id);if(u.id.equals(a.userId()))throw bad("You cannot deactivate your own account");u.active=false;users.save(u);return Map.of("message","Employee deactivated");}
 @PostMapping("/{id}/stores") public EmployeeView assignStore(@AuthenticationPrincipal Auth a,@PathVariable Long id,@RequestBody Map<String,Object> body){User u=find(a,id);Object store=body.get("storeId");if(store==null){u.storeName=null;}else{try{Long storeId=Long.valueOf(String.valueOf(store));Store selected=stores.findByIdAndTenantId(storeId,a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Store not found"));u.storeName=selected.name;}catch(NumberFormatException ex){throw bad("Invalid store ID");}}return view(users.save(u));}
}
