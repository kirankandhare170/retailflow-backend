
package com.retailflow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.retailflow.Security.Auth;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

 private final TenantSettingRepo settings;
 private final ProductRepo products;
 private final UserRepo users;
 private final SaleRepo sales;

 private final String keyId;
 private final String secret;

 private final ObjectMapper mapper = new ObjectMapper();

 private static final Map<String, Integer> MONTHLY_PRICES = Map.of(
         "STARTER", 399,
         "PROFESSIONAL", 799,
         "ENTERPRISE", 1499
 );

 public SubscriptionController(
         TenantSettingRepo settings,
         ProductRepo products,
         UserRepo users,
         SaleRepo sales,
         @Value("${razorpay.key-id}") String keyId,
         @Value("${razorpay.key-secret}") String secret
 ) {
  this.settings = settings;
  this.products = products;
  this.users = users;
  this.sales = sales;
  this.keyId = keyId;
  this.secret = secret;
 }

 private ResponseStatusException bad(String message) {
  return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
 }

 // Read subscription settings for the logged-in tenant.
 private Map<String, Object> readSettings(Auth auth) {
  return settings.findByTenantIdAndSettingKey(
          auth.tenantId(), "subscription"
  ).map(setting -> {
   try {
    return mapper.readValue(
            setting.jsonValue,
            new TypeReference<Map<String, Object>>() {}
    );
   } catch (Exception e) {
    return new HashMap<String, Object>();
   }
  }).orElseGet(HashMap::new);
 }

 // Save subscription settings for the logged-in tenant.
 private Map<String, Object> saveSettings(
         Auth auth,
         Map<String, Object> value
 ) {
  try {
   TenantSetting setting = settings
           .findByTenantIdAndSettingKey(auth.tenantId(), "subscription")
           .orElseGet(TenantSetting::new);

   setting.tenantId = auth.tenantId();
   setting.settingKey = "subscription";
   setting.jsonValue = mapper.writeValueAsString(value);

   settings.save(setting);
   return value;

  } catch (Exception e) {
   throw new ResponseStatusException(
           HttpStatus.INTERNAL_SERVER_ERROR,
           "Could not save subscription"
   );
  }
 }

 // Do not expose internal pending payment information to React.
 private Map<String, Object> publicSubscription(
         Map<String, Object> data
 ) {
  Map<String, Object> result = new LinkedHashMap<>(data);

  result.remove("pendingOrderId");
  result.remove("pendingPlanId");
  result.remove("pendingBillingCycle");
  result.remove("pendingAmount");

  return result;
 }

 private Map<String, Object> defaultSubscription() {
  Map<String, Object> result = new LinkedHashMap<>();

  result.put("plan", "NONE");
  result.put("planId", "NONE");
  result.put("planName", "No plan");
  result.put("status", "INACTIVE");
  result.put("billingCycle", "MONTHLY");
  result.put("startDate", "-");
  result.put("renewalDate", "-");
  result.put("paymentMethod", "-");
  result.put("amount", 0);

  return result;
 }

 @GetMapping("/plans")
 public List<Map<String, Object>> plans() {
  return List.of(
          Map.of(
                  "id", "STARTER",
                  "name", "Starter",
                  "price", 399,
                  "billingCycle", "MONTHLY"
          ),
          Map.of(
                  "id", "PROFESSIONAL",
                  "name", "Professional",
                  "price", 799,
                  "billingCycle", "MONTHLY"
          ),
          Map.of(
                  "id", "ENTERPRISE",
                  "name", "Enterprise",
                  "price", 1499,
                  "billingCycle", "MONTHLY"
          )
  );
 }

 @GetMapping("/current")
 public Map<String, Object> getCurrent(
         @AuthenticationPrincipal Auth auth
 ) {
  Map<String, Object> data = readSettings(auth);

  if (data.isEmpty()) {
   return defaultSubscription();
  }

  return publicSubscription(data);
 }

 // Create a Razorpay order for the selected subscription.
 @PostMapping("/payment/order")
 public Map<String, Object> paymentOrder(
         @AuthenticationPrincipal Auth auth,
         @RequestBody Map<String, Object> body
 ) throws RazorpayException {

  String planId = String.valueOf(body.get("planId"));
  String billingCycle = String.valueOf(
          body.getOrDefault("billingCycle", "MONTHLY")
  ).toUpperCase(Locale.ROOT);

  if (!MONTHLY_PRICES.containsKey(planId)) {
   throw bad("Invalid subscription plan");
  }

  if (!Set.of("MONTHLY", "YEARLY").contains(billingCycle)) {
   throw bad("Invalid billing cycle");
  }

  if (keyId == null || keyId.isBlank()
          || secret == null || secret.isBlank()) {
   throw bad("Razorpay is not configured");
  }

  int monthlyPrice = MONTHLY_PRICES.get(planId);

  // Yearly price = 10 months, as displayed in the frontend.
  int amountRupees = billingCycle.equals("YEARLY")
          ? monthlyPrice * 10
          : monthlyPrice;

  long amountPaise = BigDecimal.valueOf(amountRupees)
          .movePointRight(2)
          .longValueExact();

  JSONObject orderRequest = new JSONObject()
          .put("amount", amountPaise)
          .put("currency", "INR")
          .put(
                  "receipt",
                  "sub_" + auth.tenantId() + "_" + System.currentTimeMillis()
          )
          .put(
                  "notes",
                  new JSONObject()
                          .put("tenantId", String.valueOf(auth.tenantId()))
                          .put("planId", planId)
                          .put("billingCycle", billingCycle)
          );

  RazorpayClient razorpay = new RazorpayClient(keyId, secret);
  Order order = razorpay.orders.create(orderRequest);

  String orderId = order.get("id");

  // Store the pending order against this tenant.
  Map<String, Object> data = readSettings(auth);

  data.put("pendingOrderId", orderId);
  data.put("pendingPlanId", planId);
  data.put("pendingBillingCycle", billingCycle);
  data.put("pendingAmount", amountRupees);

  saveSettings(auth, data);

  return Map.of(
          "keyId", keyId,
          "orderId", orderId,
          "amount", amountPaise,
          "currency", "INR",
          "planId", planId,
          "billingCycle", billingCycle
  );
 }

 public record Verify(
         String razorpay_order_id,
         String razorpay_payment_id,
         String razorpay_signature
 ) {}

 // Verify Razorpay payment and activate the subscription.
 @PostMapping("/payment/verify")
 public Map<String, Object> verifyPayment(
         @AuthenticationPrincipal Auth auth,
         @RequestBody Verify payment
 ) throws RazorpayException {

  Map<String, Object> data = readSettings(auth);

  String savedOrderId = (String) data.get("pendingOrderId");
  String planId = (String) data.get("pendingPlanId");
  String billingCycle = (String) data.get("pendingBillingCycle");

  if (savedOrderId == null || planId == null || billingCycle == null) {
   throw bad("No pending subscription payment found");
  }

  if (payment.razorpay_order_id() == null
          || !savedOrderId.equals(payment.razorpay_order_id())) {
   throw bad("Razorpay order does not match");
  }

  if (payment.razorpay_payment_id() == null
          || payment.razorpay_signature() == null) {
   throw bad("Payment details are incomplete");
  }

  JSONObject verification = new JSONObject()
          .put("razorpay_order_id", savedOrderId)
          .put("razorpay_payment_id", payment.razorpay_payment_id())
          .put("razorpay_signature", payment.razorpay_signature());

  if (!Utils.verifyPaymentSignature(verification, secret)) {
   throw bad("Payment verification failed");
  }

  int amount = ((Number) data.get("pendingAmount")).intValue();

  LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

  LocalDate renewalDate = billingCycle.equals("YEARLY")
          ? today.plusYears(1)
          : today.plusMonths(1);

  String planName = switch (planId) {
   case "STARTER" -> "Starter";
   case "PROFESSIONAL" -> "Professional";
   case "ENTERPRISE" -> "Enterprise";
   default -> throw bad("Invalid subscription plan");
  };

  data.put("plan", planId);
  data.put("planId", planId);
  data.put("planName", planName);
  data.put("status", "ACTIVE");
  data.put("billingCycle", billingCycle);
  data.put("startDate", today.toString());
  data.put("renewalDate", renewalDate.toString());
  data.put("paymentMethod", "RAZORPAY");
  data.put("amount", amount);
  data.put("razorpayOrderId", savedOrderId);
  data.put("razorpayPaymentId", payment.razorpay_payment_id());

  data.remove("pendingOrderId");
  data.remove("pendingPlanId");
  data.remove("pendingBillingCycle");
  data.remove("pendingAmount");

  saveSettings(auth, data);

  return publicSubscription(data);
 }

 @GetMapping("/usage")
 public Map<String, Object> usage(
         @AuthenticationPrincipal Auth auth
 ) {
  return Map.of(
          "products", products.findByTenantId(auth.tenantId()).size(),
          "employees", users.findByTenantIdOrderByFullNameAsc(
                  auth.tenantId()
          ).size(),
          "sales", sales.findByTenantIdOrderByCreatedAtDesc(
                  auth.tenantId()
          ).size()
  );
 }

 @GetMapping("/invoices")
 public List<Object> invoices() {
  return List.of();
 }

 @PostMapping("/cancel")
 public Map<String, Object> cancel(
         @AuthenticationPrincipal Auth auth
 ) {
  Map<String, Object> data = defaultSubscription();
  data.put("status", "CANCELLED");
  data.put("billingCycle", "MONTHLY");

  saveSettings(auth, data);
  return data;
 }
}
