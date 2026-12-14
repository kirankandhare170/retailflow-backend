package com.retailflow;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final TenantRepo tenants; private final UserRepo users; private final StoreRepo stores; private final PasswordEncoder enc; private final Security sec;
 public AuthController(TenantRepo t,UserRepo u,StoreRepo st,PasswordEncoder e,Security s){tenants=t;users=u;stores=st;enc=e;sec=s;}
 public record Register(String companyName,String tenantSlug,String ownerName,String email,String phone,String password,String confirmPassword){}
 public record Login(String tenantSlug,String email,String password){}
 private Map<String,Object> response(User u,Tenant t){return Map.of("accessToken",sec.token(u),"user",Map.of("id",u.id,"name",u.fullName,"email",u.email,"role",u.role),"tenant",Map.of("id",t.id,"name",t.name,"slug",t.slug));}
 @PostMapping("/register") @Transactional public Map<String,Object> register(@RequestBody Register r){
  if(r.companyName()==null||r.companyName().isBlank()||r.tenantSlug()==null||!r.tenantSlug().matches("[a-z0-9]+(?:-[a-z0-9]+)*")||r.ownerName()==null||r.ownerName().isBlank()||r.email()==null||!r.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")||r.password()==null||r.password().length()<8||(r.confirmPassword()!=null&&!r.confirmPassword().equals(r.password())))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter valid company, owner, email, slug and password details");
  String slug=r.tenantSlug().trim().toLowerCase(Locale.ROOT),email=r.email().trim().toLowerCase(Locale.ROOT);
  if(tenants.findBySlug(slug).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Company slug is already registered");
  Tenant t=new Tenant();t.name=r.companyName().trim();t.slug=slug;tenants.save(t);
  User u=new User();u.tenantId=t.id;u.fullName=r.ownerName().trim();u.email=email;u.phone=r.phone();u.role="OWNER";u.password=enc.encode(r.password());users.save(u);
  Store main=new Store();main.tenantId=t.id;main.name="Main Store";main.code="MAIN";stores.save(main);
  return response(u,t);
 }
 @PostMapping("/login") public Map<String,Object> login(@RequestBody Login r){
  if(r.tenantSlug()==null||r.email()==null||r.password()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Company, email and password are required");
  Tenant t=tenants.findBySlug(r.tenantSlug().trim().toLowerCase(Locale.ROOT)).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid company, email or password"));
  User u=users.findByTenantIdAndEmail(t.id,r.email().trim().toLowerCase(Locale.ROOT)).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid company, email or password"));
  if(!u.active||!enc.matches(r.password(),u.password))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid company, email or password");
  return response(u,t);
 }
 @GetMapping("/me") public Map<String,Object> me(@AuthenticationPrincipal Auth a){User u=users.findByIdAndTenantId(a.userId(),a.tenantId()).filter(x->x.active).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));Tenant t=tenants.findById(a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));return Map.of("user",Map.of("id",u.id,"name",u.fullName,"email",u.email,"role",u.role),"tenant",Map.of("id",t.id,"name",t.name,"slug",t.slug));}
 @PostMapping("/logout") public Map<String,String> logout(){return Map.of("message","Logged out. Remove the access token on the client.");}
 @PostMapping("/forgot-password") public Map<String,String> forgot(@RequestBody Map<String,String> body){return Map.of("message","If the account exists, password reset instructions will be sent when email delivery is configured.");}
 @PostMapping("/reset-password") public Map<String,String> reset(){throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED,"Password reset is unavailable until SMTP delivery and reset-token storage are configured.");}
}
