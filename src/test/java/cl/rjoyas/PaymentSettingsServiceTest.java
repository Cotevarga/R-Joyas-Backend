package cl.rjoyas;

import cl.rjoyas.repository.PaymentSettingsRepository;
import cl.rjoyas.service.PaymentSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PaymentSettingsServiceTest {
 @Autowired PaymentSettingsService settings;
 @Autowired PaymentSettingsRepository repository;

 @Test void encryptsFlowCredentialsAndReturnsOnlyConfigurationStatus(){
  var view=settings.saveSettings(new PaymentSettingsService.SettingsRequest(
   "sandbox-api-key","sandbox-secret","SANDBOX","ventas@rjoyas.cl","Banco de prueba",false,false));
  assertTrue(view.apiKeyConfigured());
  assertTrue(view.secretKeyConfigured());
  assertFalse(view.toString().contains("sandbox-api-key"));
  assertFalse(view.toString().contains("sandbox-secret"));
  assertFalse(view.bankTransferEnabled());
  var stored=repository.findById(1L).orElseThrow();
  assertNotEquals("sandbox-api-key",stored.getFlowApiKeyEncrypted());
  assertNotEquals("sandbox-secret",stored.getFlowSecretKeyEncrypted());
  var resolved=settings.resolveCredentials();
  assertEquals("sandbox-api-key",resolved.apiKey());
  assertEquals("sandbox-secret",resolved.secretKey());
 }

 @Test void savesEnabledPaymentMethodsAndEncryptsAdditionalProviderTokens(){
  var view=settings.saveSettings(new PaymentSettingsService.SettingsRequest(
   "flow-key","flow-secret","SANDBOX","ventas@rjoyas.cl",null,
   true,true,"5970","transbank-secret",true,"Banco Estado","Cuenta Vista","12345678",
   "12.345.678-5","Titular","pagos@rjoyas.cl","Enviar comprobante al correo",
   true,"56912345678","Hola, quiero pagar mi pedido.",true,"public-key","mercado-token",
   false,false,false,false));

  assertTrue(view.flowEnabled());
  assertTrue(view.webpayEnabled());
  assertTrue(view.transbankConfigured());
  assertTrue(view.bankTransferEnabled());
  assertTrue(view.whatsappEnabled());
  assertTrue(view.mercadoPagoConfigured());
  assertFalse(view.toString().contains("transbank-secret"));
  assertFalse(view.toString().contains("mercado-token"));

  var stored=repository.findById(1L).orElseThrow();
  assertNotEquals("transbank-secret",stored.getTransbankApiKeyEncrypted());
  assertNotEquals("mercado-token",stored.getMercadoPagoAccessTokenEncrypted());
  assertTrue(view.bankAccountDetails().contains("Cuenta Vista"));
  var reloaded=settings.getSettings();
  assertEquals("Banco Estado",reloaded.bankName());
  assertEquals("Cuenta Vista",reloaded.bankAccountType());
  assertEquals("12345678",reloaded.bankAccountNumber());
  assertEquals("12.345.678-5",reloaded.bankAccountRut());
  assertEquals("Titular",reloaded.bankAccountHolder());
  assertEquals("pagos@rjoyas.cl",reloaded.receiptEmail());
  assertEquals("Enviar comprobante al correo",reloaded.bankTransferInstructions());
  assertTrue(reloaded.bankTransferEnabled());
  assertTrue(reloaded.whatsappEnabled());
  assertEquals("56912345678",reloaded.whatsappNumber());
  assertTrue(reloaded.mercadoPagoEnabled());
 }
}
