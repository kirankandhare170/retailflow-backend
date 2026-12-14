package com.retailflow;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/inventory")
public class InventoryReadController {
 private final ProductRepo products; private final StockAdjustmentRepo adjustments;
 public InventoryReadController(ProductRepo p,StockAdjustmentRepo a){products=p;adjustments=a;}
 @GetMapping public List<Product> list(@AuthenticationPrincipal Auth a,@RequestParam(required=false) String search,@RequestParam(required=false) String category){return products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId()).stream().filter(p->search==null||p.name.toLowerCase().contains(search.toLowerCase())||p.sku.toLowerCase().contains(search.toLowerCase())).filter(p->category==null||category.equalsIgnoreCase(p.category)).toList();}
 @GetMapping("/products/{id}") public Product stock(@AuthenticationPrincipal Auth a,@PathVariable Long id){return products.findByIdAndTenantId(id,a.tenantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));}
 @GetMapping("/low-stock") public List<Product> low(@AuthenticationPrincipal Auth a){return list(a,null,null).stream().filter(p->p.stock>0&&p.stock<=p.minimumStock).toList();}
 @GetMapping("/out-of-stock") public List<Product> out(@AuthenticationPrincipal Auth a){return list(a,null,null).stream().filter(p->p.stock<=0).toList();}
 @GetMapping("/products/{id}/movements") public List<StockAdjustment> movements(@AuthenticationPrincipal Auth a,@PathVariable Long id){if(products.findByIdAndTenantId(id,a.tenantId()).isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found");return adjustments.findByTenantIdOrderByCreatedAtDesc(a.tenantId()).stream().filter(x->x.productId.equals(id)).toList();}
 @PostMapping("/transfers") public ResponseEntity<?> transfers(){throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED,"Multi-store stock transfers are not enabled until store-level inventory is configured.");}
}
