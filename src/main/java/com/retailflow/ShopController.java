package com.retailflow;
import com.razorpay.*;
import java.math.*;
import java.util.*;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.retailflow.Security.Auth;
@RestController @RequestMapping("/api")
public class ShopController {
 private final ProductRepo products; private final SaleRepo sales; private final CustomerRepo customers;
 private final String keyId, secret;
 public ShopController(ProductRepo p, SaleRepo s, CustomerRepo c, @Value("${razorpay.key-id}") String k, @Value("${razorpay.key-secret}") String sk) {
  products=p; sales=s; customers=c; keyId=k; secret=sk; }
 record Line(Long productId, int quantity) {}
 record NewSale(String paymentMethod, Long customerId, List<Line> items) {}
 record Verify(String razorpay_order_id, String razorpay_payment_id, String razorpay_signature) {}

 private static ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }

 @GetMapping("/products")
 public List<Product> list(@AuthenticationPrincipal Auth a) { return products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId()); }

 @GetMapping("/products/{id}")
 public Product getProduct(@AuthenticationPrincipal Auth a, @PathVariable Long id) {
  return products.findByIdAndTenantId(id, a.tenantId()).filter(p -> p.active)
   .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
 }
 @GetMapping("/products/search")
 public List<Product> searchProducts(@AuthenticationPrincipal Auth a, @RequestParam(defaultValue="") String keyword) {
  String q = keyword.trim().toLowerCase(Locale.ROOT);
  return products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId()).stream()
   .filter(p -> (p.name != null && p.name.toLowerCase(Locale.ROOT).contains(q)) ||
    (p.sku != null && p.sku.toLowerCase(Locale.ROOT).contains(q)) ||
    (p.barcode != null && p.barcode.toLowerCase(Locale.ROOT).contains(q))).toList();
 }
 @GetMapping("/products/categories")
 public List<String> categories(@AuthenticationPrincipal Auth a) {
  return products.findByTenantIdAndActiveTrueOrderByNameAsc(a.tenantId()).stream()
   .map(p -> p.category).filter(Objects::nonNull).distinct().sorted().toList();
 }
 @GetMapping("/products/barcode")
 public Product barcode(@AuthenticationPrincipal Auth a, @RequestParam String barcode) {
  return products.findByTenantIdAndBarcodeAndActiveTrue(a.tenantId(), barcode)
   .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
 }
 @PutMapping("/products/{id}")
 @Transactional
 public Product updateProduct(@AuthenticationPrincipal Auth a, @PathVariable Long id, @RequestBody Product input) {
  Product p = products.findByIdAndTenantId(id, a.tenantId()).filter(x -> x.active)
   .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
  validateProduct(input);
  if (products.existsByTenantIdAndSkuAndIdNot(a.tenantId(),input.sku.trim(),id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"SKU already exists");
  p.name=input.name.trim(); p.sku=input.sku.trim(); p.barcode=input.barcode; p.category=input.category;
  p.description=input.description; p.purchasePrice=input.purchasePrice; p.sellingPrice=input.sellingPrice;
  p.gstRate=input.gstRate == null ? BigDecimal.ZERO : input.gstRate; p.minimumStock=input.minimumStock;
  return products.save(p);
 }
 @DeleteMapping("/products/{id}")
 @Transactional
 public Map<String,String> deactivateProduct(@AuthenticationPrincipal Auth a, @PathVariable Long id) {
  Product p = products.findByIdAndTenantId(id, a.tenantId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
  p.active=false; products.save(p); return Map.of("message", "Product deactivated");
 }
 private void validateProduct(Product p) {
  if (p.name==null || p.name.isBlank() || p.sku==null || p.sku.isBlank() || p.sellingPrice==null ||
   p.sellingPrice.signum()<0 || p.minimumStock<0 || (p.purchasePrice!=null && p.purchasePrice.signum()<0) ||
   (p.gstRate!=null && (p.gstRate.signum()<0 || p.gstRate.compareTo(BigDecimal.valueOf(100))>0)))
   throw bad("Invalid product details");
 }

 @PostMapping("/products")
 public Product create(@AuthenticationPrincipal Auth a, @RequestBody Product p) {
  validateProduct(p); if (p.openingStock<0) throw bad("Opening stock cannot be negative");
  if (products.existsByTenantIdAndSku(a.tenantId(),p.sku.trim())) throw new ResponseStatusException(HttpStatus.CONFLICT,"SKU already exists");
  p.id=null; p.tenantId=a.tenantId(); p.stock=p.openingStock;
  if (p.gstRate==null) p.gstRate=BigDecimal.ZERO;
  return products.save(p);
 }
 @GetMapping("/sales")
 public List<Sale> history(@AuthenticationPrincipal Auth a) { return sales.findByTenantIdOrderByCreatedAtDesc(a.tenantId()); }
 @GetMapping("/sales/{id}")
 public Sale getSale(@AuthenticationPrincipal Auth a, @PathVariable Long id) { return sales.findByIdAndTenantId(id,a.tenantId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Sale not found")); }

 @PostMapping("/sales") @Transactional(rollbackFor=Exception.class)
 public Map<String,Object> sell(@AuthenticationPrincipal Auth a, @RequestBody NewSale r) throws RazorpayException {
  if (r.items()==null || r.items().isEmpty()) throw bad("Cart is empty");
  if (r.paymentMethod()==null || !Set.of("CASH","UPI","CARD","BANK_TRANSFER").contains(r.paymentMethod())) throw bad("Unsupported payment method");
  boolean online = "UPI".equals(r.paymentMethod()) || "CARD".equals(r.paymentMethod());
  if (online && (keyId == null || keyId.isBlank() || secret == null || secret.isBlank())) throw bad("Online payments are not configured. Add Razorpay test credentials first.");
  Sale s = new Sale(); s.tenantId=a.tenantId(); s.userId=a.userId(); s.paymentMethod=r.paymentMethod();
  if (r.customerId()!=null) { Customer customer=customers.findByIdAndTenantId(r.customerId(),a.tenantId()).filter(x->x.active).orElseThrow(()->bad("Customer not found")); s.customerId=customer.id; s.customerName=customer.name; }
  BigDecimal sub = BigDecimal.ZERO, gst = BigDecimal.ZERO;
  for (Line l : r.items()) {
   if (l.productId()==null || l.quantity()<=0) throw bad("Invalid sale item");
   Product p = products.findByIdAndTenantId(l.productId(), a.tenantId()).filter(x -> x.active).orElseThrow(() -> bad("Product not found"));
   if (l.quantity()<=0 || products.take(p.id, a.tenantId(), l.quantity())==0) throw bad("Not enough stock: " + p.name);
   BigDecimal amount = p.sellingPrice.multiply(BigDecimal.valueOf(l.quantity()));
   sub = sub.add(amount); BigDecimal rate = p.gstRate == null ? BigDecimal.ZERO : p.gstRate;
   gst = gst.add(amount.multiply(rate).movePointLeft(2));
   var i = new Sale.Item(); i.productId=p.id; i.name=p.name; i.sku=p.sku; i.quantity=l.quantity(); i.price=p.sellingPrice; i.gstRate=rate;
   s.items.add(i);
  }
  s.subtotal=sub.setScale(2, RoundingMode.HALF_UP); s.gst=gst.setScale(2, RoundingMode.HALF_UP); s.total=s.subtotal.add(s.gst).setScale(2, RoundingMode.HALF_UP);
  s.status = online ? "PENDING" : "PAID";
  if (online) {
   JSONObject o = new JSONObject().put("amount", s.total.movePointRight(2).longValueExact()).put("currency", "INR");
   com.razorpay.Order order = new RazorpayClient(keyId, secret).orders.create(o);
   s.razorpayOrderId = order.get("id");
  }
  sales.save(s);
  return Map.of("sale", s, "keyId", keyId);
 }
 @PostMapping("/sales/{id}/verify") @Transactional(rollbackFor=Exception.class)
 public Sale verify(@AuthenticationPrincipal Auth a, @PathVariable Long id, @RequestBody Verify v) throws RazorpayException {
  Sale s = pending(a, id);
  JSONObject o = new JSONObject().put("razorpay_order_id", s.razorpayOrderId)
   .put("razorpay_payment_id", v.razorpay_payment_id()).put("razorpay_signature", v.razorpay_signature());
  if (!Utils.verifyPaymentSignature(o, secret)) throw bad("Payment verification failed");
  s.status="PAID"; s.razorpayPaymentId=v.razorpay_payment_id();
  return sales.save(s);
 }
 @PostMapping("/sales/{id}/cancel") @Transactional
 public Sale cancel(@AuthenticationPrincipal Auth a, @PathVariable Long id) {
  Sale s = pending(a, id);
  s.items.forEach(i -> products.restore(i.productId, a.tenantId(), i.quantity));
  s.status="CANCELLED";
  return sales.save(s);
 }
 private Sale pending(Auth a, Long id) {
  Sale s = sales.findByIdAndTenantId(id, a.tenantId()).orElseThrow(() -> bad("Sale not found"));
  if (!"PENDING".equals(s.status)) throw bad("Sale is not pending");
  return s;
 }
}
