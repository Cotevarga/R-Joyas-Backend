package cl.rjoyas.controller;

import cl.rjoyas.service.OrderService;
import cl.rjoyas.service.PaymentMethodsService;
import cl.rjoyas.service.PaymentProviderService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentProviderController {
 private final PaymentMethodsService methods;
 private final PaymentProviderService providers;

 public PaymentProviderController(PaymentMethodsService methods, PaymentProviderService providers) {
  this.methods = methods;
  this.providers = providers;
 }

 @GetMapping("/methods")
 public PaymentMethodsService.PaymentMethodsView methods() { return methods.availableMethods(); }

 @PostMapping("/webpay/create")
 public PaymentProviderService.CheckoutStart createWebpay(@RequestBody OrderService.CreateFlowOrderRequest request) {
  return providers.createWebpay(request);
 }

 @PostMapping("/mercadopago/create")
 public PaymentProviderService.CheckoutStart createMercadoPago(@RequestBody OrderService.CreateFlowOrderRequest request) {
  return providers.createMercadoPago(request);
 }

 @PostMapping("/transfer/create")
 public PaymentProviderService.CheckoutStart createTransfer(@RequestBody OrderService.CreateFlowOrderRequest request) {
  return providers.createBankTransfer(request);
 }

 @PostMapping("/whatsapp/create")
 public PaymentProviderService.CheckoutStart createWhatsapp(@RequestBody OrderService.CreateFlowOrderRequest request) {
  return providers.createWhatsappOrder(request);
 }

 @PostMapping("/webpay/return")
 public ResponseEntity<Void> webpayReturn(
  @RequestParam(name = "token_ws", required = false) String token,
  @RequestParam(name = "TBK_TOKEN", required = false) String rejectedToken) {
  if (token == null || token.isBlank()) return redirect(providers.frontendCheckoutUrl());
  String saleCode = providers.completeWebpay(token);
  return redirect(providers.frontendReceiptUrl(saleCode));
 }

 @GetMapping("/mercadopago/return")
 public ResponseEntity<Void> mercadoPagoReturn(
  @RequestParam(name = "payment_id", required = false) String paymentId,
  @RequestParam(name = "external_reference", required = false) String saleCode,
  @RequestParam(name = "status", required = false) String status,
  @RequestParam(name = "receipt", required = false) String receiptToken) {
  if (!"approved".equalsIgnoreCase(status) || paymentId == null || saleCode == null)
   return redirect(providers.frontendCheckoutUrl());
  providers.validateMercadoPagoReceipt(saleCode, receiptToken);
  String confirmedSaleCode = providers.completeMercadoPago(paymentId, saleCode);
  return redirect(providers.frontendReceiptUrl(confirmedSaleCode));
 }

 @PostMapping("/mercadopago/webhook")
 public ResponseEntity<Void> mercadoPagoWebhook(
  @RequestParam(name = "data.id", required = false) String queryPaymentId,
  @RequestHeader(name = "x-signature", required = false) String signature,
  @RequestHeader(name = "x-request-id", required = false) String requestId,
  @RequestBody(required = false) Map<String, Object> notification) {
  if (notification == null || !"payment".equalsIgnoreCase(String.valueOf(notification.get("type"))))
   return ResponseEntity.ok().build();
  String paymentId = queryPaymentId == null ? nestedPaymentId(notification) : queryPaymentId;
  providers.verifyMercadoPagoSignature(paymentId, requestId, signature);
  providers.processMercadoPagoNotification(paymentId);
  return ResponseEntity.ok().build();
 }

 private String nestedPaymentId(Map<String, Object> notification) {
  Object data = notification.get("data");
  if (!(data instanceof Map<?, ?> dataMap)) return null;
  Object id = dataMap.get("id");
  return id == null ? null : String.valueOf(id);
 }

 private ResponseEntity<Void> redirect(String location) {
  return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, URI.create(location).toString()).build();
 }
}
