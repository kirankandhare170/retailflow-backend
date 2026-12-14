package com.retailflow;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/reports")
public class ReportsController {
 private final SaleRepo sales; private final ProductRepo products;
 public ReportsController(SaleRepo s,ProductRepo p){sales=s;products=p;}
 private List<Sale> all(Auth a){return sales.findByTenantIdOrderByCreatedAtDesc(a.tenantId()).stream().filter(s->"PAID".equals(s.status)).toList();}
 @GetMapping("/sales") public Map<String,Object> sales(@AuthenticationPrincipal Auth a){List<Sale> list=all(a);BigDecimal total=list.stream().map(s->s.total).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);return Map.of("count",list.size(),"total",total,"sales",list);}
 @GetMapping("/profit-loss") public Map<String,Object> profit(@AuthenticationPrincipal Auth a){BigDecimal revenue=all(a).stream().map(s->s.total).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal cost=all(a).stream().flatMap(s->s.items.stream()).map(i->{Product p=products.findByIdAndTenantId(i.productId,a.tenantId()).orElse(null);return p==null||p.purchasePrice==null?BigDecimal.ZERO:p.purchasePrice.multiply(BigDecimal.valueOf(i.quantity));}).reduce(BigDecimal.ZERO,BigDecimal::add);return Map.of("revenue",revenue,"costOfGoods",cost,"grossProfit",revenue.subtract(cost));}
 @GetMapping("/inventory") public Map<String,Object> inventory(@AuthenticationPrincipal Auth a){List<Product> ps=products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId());BigDecimal value=ps.stream().map(p->(p.purchasePrice==null?BigDecimal.ZERO:p.purchasePrice).multiply(BigDecimal.valueOf(p.stock))).reduce(BigDecimal.ZERO,BigDecimal::add);return Map.of("productCount",ps.size(),"stockUnits",ps.stream().mapToInt(p->p.stock).sum(),"stockValue",value,"products",ps);}
 @GetMapping("/top-products") public List<Map<String,Object>> top(@AuthenticationPrincipal Auth a){Map<Long,Integer> map=new HashMap<>();for(Sale s:all(a))for(Sale.Item i:s.items)map.merge(i.productId,i.quantity,Integer::sum);return map.entrySet().stream().sorted(Map.Entry.<Long,Integer>comparingByValue().reversed()).map(e->{Product p=products.findByIdAndTenantId(e.getKey(),a.tenantId()).orElse(null);return Map.<String,Object>of("productId",e.getKey(),"name",p==null?"Deleted product":p.name,"quantitySold",e.getValue());}).toList();}
 @GetMapping("/payments") public Map<String,Object> payments(@AuthenticationPrincipal Auth a){Map<String,Object> out=new LinkedHashMap<>();for(Sale s:all(a))out.merge(s.paymentMethod,s.total,(old,v)->((BigDecimal)old).add((BigDecimal)v));return out;}
 @GetMapping("/tax") public Map<String,Object> tax(@AuthenticationPrincipal Auth a){BigDecimal tax=all(a).stream().map(s->s.gst==null?BigDecimal.ZERO:s.gst).reduce(BigDecimal.ZERO,BigDecimal::add);return Map.of("gstCollected",tax);}
 @GetMapping("/{type}/export") public ResponseEntity<byte[]> export(@AuthenticationPrincipal Auth a,@PathVariable String type){String csv="id,createdAt,paymentMethod,status,total\n"+all(a).stream().map(s->s.id+","+s.createdAt+","+s.paymentMethod+","+s.status+","+s.total).reduce("",(x,y)->x+y+"\n");return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv")).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=retailflow-"+type+".csv").body(csv.getBytes(StandardCharsets.UTF_8));}
}
