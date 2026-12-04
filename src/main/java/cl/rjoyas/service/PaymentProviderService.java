package cl.rjoyas.service;

import cl.rjoyas.entity.PurchaseOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class PaymentProviderService {
 private static final String WEBPAY_PATH = "/rswebpaytransaction/api/webpay/v1.2/transactions";
 private static final String MERCADO_PAGO_API = "https://api.mercadopago.com";
 private final OrderService orders;
 private final PaymentMethodsService methods;
 private final RestClient restClient;
 @Value("${TRANSBANK_ENVIRONMENT:TEST}") private String transbankEnvironment;
 @Value("${MERCADOPAGO_ENVIRONMENT:TEST}") private String mercadoPagoEnvironment;
 @Value("${app.backend.base-url:http://localhost:8080}") private String backendBaseUrl;
 @Value("${app.frontend.base-url:http://localhost:5173}") private String frontendBaseUrl;

 public PaymentProviderService(OrderService orders, PaymentMethodsService methods, RestClient.Builder builder) {
  this.orders = orders;
  this.methods = methods;
  this.restClient = builder.build();
 }

 public record CheckoutStart(String saleCode, String paymentMethod, BigDecimal totalAmount,
                             String redirectUrl, boolean pendingConfirmation, String bankAccountDetails,
                             String whatsappNumber, String whatsappMessage, String receiptToken) {
  public CheckoutStart(String saleCode, String paymentMethod, BigDecimal totalAmount, String redirectUrl,
                       boolean pendingConfirmation, String bankAccountDetails, String receiptToken) {
   this(saleCode, paymentMethod, totalAmount, redirectUrl, pendingConfirmation, bankAccountDetails, null, null, receiptToken);
  }
 }

 @Transactional
 public CheckoutStart createWebpay(OrderService.CreateFlowOrderRequest request) {
  if (!methods.isWebpayEnabled()) throw new IllegalStateException("Webpay no está habilitado o configurado");
  var order = orders.createPendingOrder(request, "WEBPAY");
  String baseUrl = "PRODUCTION".equalsIgnoreCase(transbankEnvironment)
   ? "https://webpay3g.transbank.cl" : "https://webpay3gint.transbank.cl";
  Map<String, Object> body = Map.of(
   "buy_order", order.saleCode(),
   "session_id", order.flowToken(),
   "amount", order.totalAmount().longValueExact(),
   "return_url", backendBaseUrl + "/api/v1/payments/webpay/return"
  );
  Map<?, ?> response = restClient.post().uri(baseUrl + WEBPAY_PATH)
   .header("Tbk-Api-Key-Id", methods.transbankCommerceCode())
   .header("Tbk-Api-Key-Secret", methods.transbankApiKey())
   .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
  String token = stringValue(response, "token");
  String url = stringValue(response, "url");
  if (token == null || url == null) throw new IllegalStateException("Transbank devolvió una sesión incompleta");
  orders.updateFlowToken(order.saleCode(), token);
  return new CheckoutStart(order.saleCode(), "WEBPAY", order.totalAmount(), url + "?token_ws=" + token, false, null, order.receiptToken());
 }

 @Transactional
 public CheckoutStart createMercadoPago(OrderService.CreateFlowOrderRequest request) {
  if (!methods.isMercadoPagoEnabled()) throw new IllegalStateException("Mercado Pago no está habilitado o configurado");
  var order = orders.createPendingOrder(request, "MERCADOPAGO");
  PurchaseOrder savedOrder = orders.getOrder(order.saleCode());
  List<Map<String, Object>> items = new ArrayList<>();
  savedOrder.getItems().forEach(line -> {
   Map<String, Object> item = new HashMap<>();
   item.put("title", line.getProductTitle());
   item.put("quantity", line.getQuantity());
   item.put("unit_price", line.getSubtotal().divide(BigDecimal.valueOf(line.getQuantity()), 2, java.math.RoundingMode.HALF_UP));
   item.put("currency_id", "CLP");
   items.add(item);
  });
  BigDecimal itemTotal = savedOrder.getItems().stream().map(line -> line.getSubtotal())
   .reduce(BigDecimal.ZERO, BigDecimal::add);
  BigDecimal shipping = savedOrder.getTotalAmount().subtract(itemTotal);
  if (shipping.signum() > 0) {
   items.add(Map.of("title", "Despacho", "quantity", 1, "unit_price", shipping, "currency_id", "CLP"));
  }
  Map<String, Object> body = new HashMap<>();
  body.put("items", items);
  body.put("external_reference", order.saleCode());
  body.put("payer", Map.of("email", savedOrder.getBuyerEmail()));
  body.put("notification_url", backendBaseUrl + "/api/v1/payments/mercadopago/webhook");
  body.put("back_urls", Map.of(
   "success", backendBaseUrl + "/api/v1/payments/mercadopago/return?receipt=" + order.receiptToken(),
   "failure", backendBaseUrl + "/api/v1/payments/mercadopago/return",
   "pending", backendBaseUrl + "/api/v1/payments/mercadopago/return"
  ));
  body.put("auto_return", "approved");
  body.put("statement_descriptor", "R JOYAS");
  Map<?, ?> response = restClient.post().uri(MERCADO_PAGO_API + "/checkout/preferences")
   .header(HttpHeaders.AUTHORIZATION, "Bearer " + methods.mercadoPagoAccessToken())
   .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
  String preferenceId = stringValue(response, "id");
  String redirectUrl = stringValue(response,
   "PRODUCTION".equalsIgnoreCase(mercadoPagoEnvironment) ? "init_point" : "sandbox_init_point");
  if (redirectUrl == null) redirectUrl = stringValue(response, "init_point");
  if (preferenceId == null || redirectUrl == null)
   throw new IllegalStateException("Mercado Pago devolvió una preferencia incompleta");
  orders.updateFlowToken(order.saleCode(), preferenceId);
  return new CheckoutStart(order.saleCode(), "MERCADOPAGO", order.totalAmount(), redirectUrl, false, null, order.receiptToken());
 }

 @Transactional
 public CheckoutStart createBankTransfer(OrderService.CreateFlowOrderRequest request) {
  if (!methods.isBankTransferEnabled()) throw new IllegalStateException("La transferencia bancaria no está habilitada o configurada");
  var order = orders.createPendingOrder(request, "BANK_TRANSFER");
  String details = methods.availableMethods().bankAccountDetails();
  return new CheckoutStart(order.saleCode(), "BANK_TRANSFER", order.totalAmount(), null, true, details, order.receiptToken());
 }

 @Transactional
 public CheckoutStart createWhatsappOrder(OrderService.CreateFlowOrderRequest request) {
  if (!methods.isWhatsappEnabled()) throw new IllegalStateException("El pago por WhatsApp no está habilitado o configurado");
  var order = orders.createPendingOrder(request, "WHATSAPP");
  var paymentSettings = methods.availableMethods();
  return new CheckoutStart(order.saleCode(), "WHATSAPP", order.totalAmount(), null, true, null,
   paymentSettings.whatsappNumber(), paymentSettings.whatsappMessage(), order.receiptToken());
 }

 @Transactional
 public String completeWebpay(String token) {
  PurchaseOrder order = orders.findByFlowToken(token);
  requireProviderOrder(order, "WEBPAY");
  if ("pagada".equals(order.getStatus())) return order.getSaleCode();
  if (!"pendiente_pago".equals(order.getStatus())) throw new IllegalStateException("La orden no está pendiente de pago");
  String baseUrl = "PRODUCTION".equalsIgnoreCase(transbankEnvironment)
   ? "https://webpay3g.transbank.cl" : "https://webpay3gint.transbank.cl";
  Map<?, ?> response = restClient.put().uri(baseUrl + WEBPAY_PATH + "/" + token)
   .header("Tbk-Api-Key-Id", methods.transbankCommerceCode())
   .header("Tbk-Api-Key-Secret", methods.transbankApiKey())
   .contentType(MediaType.APPLICATION_JSON).retrieve().body(Map.class);
  String buyOrder = stringValue(response, "buy_order");
  String status = stringValue(response, "status");
  String responseCode = stringValue(response, "response_code");
  BigDecimal amount = decimalValue(response, "amount");
  if (!order.getSaleCode().equals(buyOrder) || !"AUTHORIZED".equals(status)
   || !"0".equals(responseCode) || amount == null || amount.compareTo(order.getTotalAmount()) != 0)
   throw new IllegalStateException("Transbank no confirmó una transacción válida");
  String authorizationCode = stringValue(response, "authorization_code");
  return orders.confirmPayment(order.getSaleCode(), authorizationCode).saleCode();
 }

 @Transactional
 public String completeMercadoPago(String paymentId, String expectedSaleCode) {
  if (!methods.isMercadoPagoConfigured()) throw new IllegalStateException("Mercado Pago aún no está configurado");
  Map<?, ?> payment = fetchMercadoPagoPayment(paymentId);
  String saleCode = stringValue(payment, "external_reference");
  if (saleCode == null || (expectedSaleCode != null && !expectedSaleCode.equals(saleCode)))
   throw new IllegalStateException("La referencia del pago no coincide con la orden");
  PurchaseOrder order = orders.getOrder(saleCode);
  requireProviderOrder(order, "MERCADOPAGO");
  BigDecimal amount = decimalValue(payment, "transaction_amount");
  if (!"approved".equalsIgnoreCase(stringValue(payment, "status"))
   || amount == null || amount.compareTo(order.getTotalAmount()) != 0)
   throw new IllegalStateException("Mercado Pago no confirmó una transacción válida");
  if ("pagada".equals(order.getStatus())) {
   if (!paymentId.equals(order.getFlowOrder())) throw new IllegalStateException("La orden fue pagada con otra transacción");
   return saleCode;
  }
  if (!"pendiente_pago".equals(order.getStatus())) throw new IllegalStateException("La orden no está pendiente de pago");
  return orders.confirmPayment(saleCode, paymentId).saleCode();
 }

 @Transactional
 public void processMercadoPagoNotification(String paymentId) {
  Map<?, ?> payment = fetchMercadoPagoPayment(paymentId);
  if (!"approved".equalsIgnoreCase(stringValue(payment, "status"))) return;
  String saleCode = stringValue(payment, "external_reference");
  if (saleCode == null) throw new IllegalStateException("La notificación no identifica la orden");
  completeMercadoPago(paymentId, saleCode);
 }

 public void verifyMercadoPagoSignature(String paymentId, String requestId, String signature) {
  if (!methods.isMercadoPagoConfigured()) throw new IllegalStateException("Mercado Pago aún no está configurado");
  Map<String, String> signatureParts = Arrays.stream(signature == null ? new String[0] : signature.split(","))
   .map(part -> part.trim().split("=", 2))
   .filter(part -> part.length == 2)
   .collect(java.util.stream.Collectors.toMap(part -> part[0], part -> part[1], (first, second) -> second));
  String timestamp = signatureParts.get("ts");
  String received = signatureParts.get("v1");
  if (paymentId == null || requestId == null || timestamp == null || received == null)
   throw new ResponseStatusException(UNAUTHORIZED, "Firma de notificación incompleta");
  String manifest = "id:" + paymentId.toLowerCase(java.util.Locale.ROOT) + ";request-id:" + requestId + ";ts:" + timestamp + ";";
  String expected = hmac(manifest, methods.mercadoPagoWebhookSecret());
  if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8)))
   throw new ResponseStatusException(UNAUTHORIZED, "Firma de Mercado Pago inválida");
 }

 public String frontendReceiptUrl(String saleCode) {
  PurchaseOrder order = orders.getOrder(saleCode);
  String receiptToken = order.getReceiptToken() == null ? order.getSaleCode() : order.getReceiptToken();
  return frontendBaseUrl.replaceAll("/+$", "") + "/comprobante/" + receiptToken;
 }

 public void validateMercadoPagoReceipt(String saleCode, String receiptToken) {
  PurchaseOrder order = orders.getOrder(saleCode);
  requireProviderOrder(order, "MERCADOPAGO");
  String expected = order.getReceiptToken();
  if (expected != null && (receiptToken == null || !MessageDigest.isEqual(
   expected.getBytes(StandardCharsets.UTF_8), receiptToken.getBytes(StandardCharsets.UTF_8))))
   throw new ResponseStatusException(UNAUTHORIZED, "Enlace de comprobante inválido");
 }

 public String frontendCheckoutUrl() { return frontendBaseUrl.replaceAll("/+$", "") + "/checkout?payment=cancelled"; }

 private void requireProviderOrder(PurchaseOrder order, String method) {
  if (!method.equals(order.getPaymentMethod())) throw new IllegalStateException("El método de pago no coincide con la orden");
 }

 private String stringValue(Map<?, ?> response, String key) {
  Object value = response == null ? null : response.get(key);
  return value == null ? null : String.valueOf(value);
 }

 private Map<?, ?> fetchMercadoPagoPayment(String paymentId) {
  if (paymentId == null || paymentId.isBlank()) throw new IllegalArgumentException("ID de pago de Mercado Pago requerido");
  return restClient.get().uri(MERCADO_PAGO_API + "/v1/payments/" + paymentId)
   .header(HttpHeaders.AUTHORIZATION, "Bearer " + methods.mercadoPagoAccessToken())
   .retrieve().body(Map.class);
 }

 private BigDecimal decimalValue(Map<?, ?> response, String key) {
  Object value = response == null ? null : response.get(key);
  if (value == null) return null;
  try { return new BigDecimal(String.valueOf(value)); }
  catch (NumberFormatException exception) { return null; }
 }

 private String hmac(String value, String secret) {
  try {
   Mac mac = Mac.getInstance("HmacSHA256");
   mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
   return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
  } catch (Exception exception) {
   throw new IllegalStateException("No se pudo validar la firma de Mercado Pago", exception);
  }
 }
}
