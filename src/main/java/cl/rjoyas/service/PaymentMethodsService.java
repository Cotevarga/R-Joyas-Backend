package cl.rjoyas.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PaymentMethodsService {
 private final PaymentSettingsService settings;

 public PaymentMethodsService(PaymentSettingsService settings) {
  this.settings = settings;
 }

 public record PaymentMethodView(String id, String label, boolean enabled, String description) {}
 public record PaymentMethodsView(List<PaymentMethodView> methods, String bankAccountDetails,
                                  String whatsappNumber, String whatsappMessage) {}

 public PaymentMethodsView availableMethods() {
  var config = settings.getSettings();
  var flow = settings.resolveCredentials();
  var transbank = settings.resolveTransbankCredentials();
  boolean flowEnabled = config.flowEnabled() && (flow.configured() || "SANDBOX".equalsIgnoreCase(flow.environment()));
  boolean webpayEnabled = config.webpayEnabled() && transbank.configured();
  boolean mercadoPagoEnabled = config.mercadoPagoEnabled() && isMercadoPagoConfigured();
  boolean bankTransferEnabled = config.bankTransferEnabled() && !blank(config.bankAccountDetails());
  boolean whatsappEnabled = config.whatsappEnabled() && !blank(config.whatsappNumber());
  return new PaymentMethodsView(List.of(
   new PaymentMethodView("FLOW", "Flow.cl", flowEnabled, "Pago con tarjetas de débito y crédito."),
   new PaymentMethodView("WEBPAY", "Webpay Plus", webpayEnabled, "Pago seguro con Transbank."),
   new PaymentMethodView("MERCADOPAGO", "Mercado Pago", mercadoPagoEnabled,
    "Paga con los medios disponibles en Mercado Pago."),
   new PaymentMethodView("BANK_TRANSFER", "Transferencia bancaria", bankTransferEnabled,
    "La orden se confirma cuando se verifica la transferencia."),
   new PaymentMethodView("WHATSAPP", "Pago por WhatsApp", whatsappEnabled,
    "Coordina el pago y despacho directamente con la tienda.")
  ), bankTransferEnabled ? config.bankAccountDetails() : null,
   whatsappEnabled ? config.whatsappNumber() : null, whatsappEnabled ? config.whatsappMessage() : null);
 }

 public boolean isFlowEnabled() {
  return availableMethods().methods().stream().anyMatch(method -> "FLOW".equals(method.id()) && method.enabled());
 }

 public boolean isWebpayEnabled() {
  return availableMethods().methods().stream().anyMatch(method -> "WEBPAY".equals(method.id()) && method.enabled());
 }

 public boolean isWebpayConfigured() { return settings.resolveTransbankCredentials().configured(); }

 public boolean isMercadoPagoConfigured() {
  return !blank(settings.resolveMercadoPagoAccessToken()) && !blank(settings.mercadoPagoWebhookSecret());
 }

 public boolean isMercadoPagoEnabled() {
  return availableMethods().methods().stream().anyMatch(method -> "MERCADOPAGO".equals(method.id()) && method.enabled());
 }

 public boolean isBankTransferEnabled() {
  return availableMethods().methods().stream().anyMatch(method -> "BANK_TRANSFER".equals(method.id()) && method.enabled());
 }
 public boolean isBankTransferConfigured() { return isBankTransferEnabled(); }

 public boolean isWhatsappEnabled() {
  return availableMethods().methods().stream().anyMatch(method -> "WHATSAPP".equals(method.id()) && method.enabled());
 }

 public String transbankCommerceCode() { return settings.resolveTransbankCredentials().commerceCode(); }
 public String transbankApiKey() { return settings.resolveTransbankCredentials().apiKey(); }
 public String mercadoPagoAccessToken() { return settings.resolveMercadoPagoAccessToken(); }
 public String mercadoPagoWebhookSecret() { return settings.mercadoPagoWebhookSecret(); }

 private boolean blank(String value) { return value == null || value.isBlank(); }
}
