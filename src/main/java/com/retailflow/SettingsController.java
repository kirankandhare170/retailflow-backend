package com.retailflow;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/settings")
public class SettingsController {
 private final TenantSettingRepo repo; private final ObjectMapper mapper; private final UserRepo users; private final org.springframework.security.crypto.password.PasswordEncoder encoder;
 public SettingsController(TenantSettingRepo r,ObjectMapper m,UserRepo u,org.springframework.security.crypto.password.PasswordEncoder e){repo=r;mapper=m;users=u;encoder=e;}
 private Map<String,Object> read(Auth a,String key){return repo.findByTenantIdAndSettingKey(a.tenantId(),key).map(x->{try{return mapper.readValue(x.jsonValue,new TypeReference<Map<String,Object>>(){});}catch(Exception e){return new HashMap<String,Object>();}}).orElseGet(HashMap::new);}
 private Map<String,Object> save(Auth a,String key,Map<String,Object> body){try{TenantSetting x=repo.findByTenantIdAndSettingKey(a.tenantId(),key).orElseGet(TenantSetting::new);x.tenantId=a.tenantId();x.settingKey=key;x.jsonValue=mapper.writeValueAsString(body);repo.save(x);return body;}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid settings data");}}
 @GetMapping("/{section}") public Map<String,Object> get(@AuthenticationPrincipal Auth a,@PathVariable String section){if(!Set.of("business","invoice","tax","notifications").contains(section))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return read(a,section);}
 @PutMapping("/{section}") public Map<String,Object> put(@AuthenticationPrincipal Auth a,@PathVariable String section,@RequestBody Map<String,Object> body){if(!Set.of("business","invoice","tax","notifications").contains(section))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return save(a,section,body);}
 @PostMapping("/change-password") public Map<String,String> password(@AuthenticationPrincipal Auth a,@RequestBody Map<String,String> body){String current=body.get("currentPassword"),next=body.get("newPassword");User u=users.findByIdAndTenantId(a.userId(),a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));if(current==null||!encoder.matches(current,u.password))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Current password is incorrect");if(next==null||next.length()<8)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"New password must contain at least 8 characters");u.password=encoder.encode(next);users.save(u);return Map.of("message","Password changed successfully");}
}
