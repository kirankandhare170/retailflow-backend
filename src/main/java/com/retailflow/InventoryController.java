package com.retailflow;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api/inventory/adjustments")
public class InventoryController {
 private final ProductRepo products;private final StockAdjustmentRepo adjustments;
 public InventoryController(ProductRepo p,StockAdjustmentRepo a){products=p;adjustments=a;}
 public record AdjustmentInput(Long productId,String type,Integer quantity,String reason,String notes){}
 private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
 @GetMapping public List<StockAdjustment> list(@AuthenticationPrincipal Auth a){return adjustments.findByTenantIdOrderByCreatedAtDesc(a.tenantId());}
 @PostMapping @Transactional public ResponseEntity<StockAdjustment> create(@AuthenticationPrincipal Auth a,@RequestBody AdjustmentInput in){if(in.productId()==null||in.quantity()==null||in.quantity()<=0||in.type()==null||!Set.of("ADD","REMOVE").contains(in.type()))throw bad("Select a product, adjustment type and positive quantity");Product p=products.findByIdAndTenantId(in.productId(),a.tenantId()).filter(x->x.active).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));if("REMOVE".equals(in.type())&&p.stock<in.quantity())throw bad("Cannot remove more than available stock");p.stock="ADD".equals(in.type())?Math.addExact(p.stock,in.quantity()):p.stock-in.quantity();products.save(p);StockAdjustment x=new StockAdjustment();x.tenantId=a.tenantId();x.productId=p.id;x.productName=p.name;x.sku=p.sku;x.type=in.type();x.quantity=in.quantity();x.reason=in.reason();x.notes=in.notes();return ResponseEntity.status(HttpStatus.CREATED).body(adjustments.save(x));}
}
