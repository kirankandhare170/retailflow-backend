package com.retailflow;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/dashboard")
public class DashboardController {
 private final SaleRepo sales; private final ProductRepo products;
 public DashboardController(SaleRepo s,ProductRepo p){sales=s;products=p;}
 private List<Sale> all(Auth a){return sales.findByTenantIdOrderByCreatedAtDesc(a.tenantId());}
 private List<Sale> paid(Auth a){return all(a).stream().filter(s->"PAID".equals(s.status)).toList();}
 private BigDecimal revenue(List<Sale> list){return list.stream().map(s->s.total==null?BigDecimal.ZERO:s.total).reduce(BigDecimal.ZERO,BigDecimal::add);}
 @GetMapping("/overview") public Map<String,Object> overview(@AuthenticationPrincipal Auth a){List<Product> ps=products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId());List<Sale> ss=paid(a);return Map.of("totalSales",revenue(ss),"totalOrders",ss.size(),"totalProducts",ps.size(),"lowStockItems",ps.stream().filter(p->p.stock<=p.minimumStock).count());}
 @GetMapping("/sales-chart") public List<Map<String,Object>> chart(@AuthenticationPrincipal Auth a){List<Sale> ss=paid(a);List<Map<String,Object>> out=new ArrayList<>();for(int n=6;n>=0;n--){LocalDate d=LocalDate.now().minusDays(n);BigDecimal total=ss.stream().filter(s->s.createdAt!=null&&s.createdAt.atZone(ZoneId.systemDefault()).toLocalDate().equals(d)).map(s->s.total).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);out.add(Map.of("day",d.getDayOfWeek().toString().substring(0,3),"date",d.toString(),"sales",total));}return out;}
 @GetMapping("/recent-sales") public List<Sale> recent(@AuthenticationPrincipal Auth a){return all(a).stream().limit(10).toList();}
 @GetMapping("/low-stock") public List<Product> low(@AuthenticationPrincipal Auth a){return products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId()).stream().filter(p->p.stock<=p.minimumStock).toList();}
 @GetMapping("/top-products") public List<Map<String,Object>> top(@AuthenticationPrincipal Auth a){Map<Long,Integer> counts=new HashMap<>();for(Sale s:paid(a))for(Sale.Item i:s.items)counts.merge(i.productId,i.quantity,Integer::sum);return counts.entrySet().stream().sorted(Map.Entry.<Long,Integer>comparingByValue().reversed()).limit(10).map(e->{Product p=products.findByIdAndTenantId(e.getKey(),a.tenantId()).orElse(null);return Map.<String,Object>of("productId",e.getKey(),"name",p==null?"Deleted product":p.name,"quantitySold",e.getValue());}).toList();}
 @GetMapping("/payment-summary") public Map<String,Object> payments(@AuthenticationPrincipal Auth a){Map<String,Object> result=new LinkedHashMap<>();for(Sale s:paid(a))result.merge(s.paymentMethod==null?"UNKNOWN":s.paymentMethod,s.total==null?BigDecimal.ZERO:s.total,(old,v)->((BigDecimal)old).add((BigDecimal)v));return result;}
}
