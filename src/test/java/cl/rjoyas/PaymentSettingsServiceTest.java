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
  var stored=repository.findById(1L).orElseThrow();
  assertNotEquals("sandbox-api-key",stored.getFlowApiKeyEncrypted());
  assertNotEquals("sandbox-secret",stored.getFlowSecretKeyEncrypted());
  var resolved=settings.resolveCredentials();
  assertEquals("sandbox-api-key",resolved.apiKey());
  assertEquals("sandbox-secret",resolved.secretKey());
 }
}
