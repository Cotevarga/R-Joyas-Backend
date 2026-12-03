package cl.rjoyas.service;

import cl.rjoyas.entity.PaymentSettings;
import cl.rjoyas.repository.PaymentSettingsRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

@Service
public class PaymentSettingsService {
 private final PaymentSettingsRepository repository;
 private final SecureRandom secureRandom=new SecureRandom();
 @Value("${app.payment.encryption-key:}") private String encryptionKey;
 @Value("${FLOW_API_KEY:}") private String fallbackApiKey;
 @Value("${FLOW_SECRET_KEY:}") private String fallbackSecretKey;
 @Value("${FLOW_ENVIRONMENT:SANDBOX}") private String fallbackEnvironment;

 public PaymentSettingsService(PaymentSettingsRepository repository){this.repository=repository;}

 public record SettingsRequest(String apiKey,String secretKey,String environment,String businessEmail,String bankAccountDetails,
                               boolean clearApiKey,boolean clearSecretKey){}
 public record SettingsView(boolean apiKeyConfigured,boolean secretKeyConfigured,String environment,String baseUrl,
                            String businessEmail,String bankAccountDetails){}
 public record FlowCredentials(String apiKey,String secretKey,String environment,String baseUrl){
  public boolean configured(){return apiKey!=null&&!apiKey.isBlank()&&secretKey!=null&&!secretKey.isBlank();}
 }

 @Transactional(readOnly=true)
 public SettingsView getSettings(){
  PaymentSettings stored=repository.findById(1L).orElse(null);
  FlowCredentials credentials=resolveCredentials(stored);
  return new SettingsView(credentials.apiKey()!=null&&!credentials.apiKey().isBlank(),
   credentials.secretKey()!=null&&!credentials.secretKey().isBlank(),credentials.environment(),credentials.baseUrl(),
   stored==null?null:stored.getBusinessEmail(),stored==null?null:stored.getBankAccountDetails());
 }

 @Transactional
 public SettingsView saveSettings(SettingsRequest request){
  if(request.environment()==null||!request.environment().matches("(?i)SANDBOX|PRODUCTION"))
   throw new IllegalArgumentException("Entorno Flow inválido");
  PaymentSettings stored=repository.findById(1L).orElseGet(PaymentSettings::new);
  stored.setId(1L);
  if(request.clearApiKey())stored.setFlowApiKeyEncrypted(null);
  else if(request.apiKey()!=null&&!request.apiKey().isBlank())stored.setFlowApiKeyEncrypted(encrypt(request.apiKey()));
  if(request.clearSecretKey())stored.setFlowSecretKeyEncrypted(null);
  else if(request.secretKey()!=null&&!request.secretKey().isBlank())stored.setFlowSecretKeyEncrypted(encrypt(request.secretKey()));
  stored.setEnvironment(request.environment().toUpperCase(Locale.ROOT));
  stored.setBusinessEmail(request.businessEmail());
  stored.setBankAccountDetails(request.bankAccountDetails());
  repository.save(stored);
  return getSettings();
 }

 @Transactional(readOnly=true)
 public FlowCredentials resolveCredentials(){
  return resolveCredentials(repository.findById(1L).orElse(null));
 }

 private FlowCredentials resolveCredentials(PaymentSettings stored){
  String apiKey=stored==null||stored.getFlowApiKeyEncrypted()==null?fallbackApiKey:decrypt(stored.getFlowApiKeyEncrypted());
  String secretKey=stored==null||stored.getFlowSecretKeyEncrypted()==null?fallbackSecretKey:decrypt(stored.getFlowSecretKeyEncrypted());
  String environment=stored==null||stored.getEnvironment()==null?fallbackEnvironment:stored.getEnvironment();
  boolean production="PRODUCTION".equalsIgnoreCase(environment);
  return new FlowCredentials(apiKey,secretKey,environment,production?"https://www.flow.cl/api":"https://sandbox.flow.cl/api");
 }

 private String encrypt(String value){
  if(encryptionKey==null||encryptionKey.isBlank())
   throw new IllegalStateException("Configure PAYMENT_SETTINGS_ENCRYPTION_KEY before saving Flow secrets");
  try{
   byte[] nonce=new byte[12];secureRandom.nextBytes(nonce);
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(keyBytes(),"AES"),new GCMParameterSpec(128,nonce));
   byte[] encrypted=cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
   return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length+encrypted.length).put(nonce).put(encrypted).array());
  }catch(Exception ex){throw new IllegalStateException("Could not encrypt payment credentials",ex);}
 }

 private String decrypt(String encrypted){
  if(encryptionKey==null||encryptionKey.isBlank())
   throw new IllegalStateException("Configure PAYMENT_SETTINGS_ENCRYPTION_KEY to use stored Flow secrets");
  try{
   byte[] data=Base64.getDecoder().decode(encrypted);
   ByteBuffer buffer=ByteBuffer.wrap(data);byte[] nonce=new byte[12];buffer.get(nonce);
   byte[] ciphertext=new byte[buffer.remaining()];buffer.get(ciphertext);
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(keyBytes(),"AES"),new GCMParameterSpec(128,nonce));
   return new String(cipher.doFinal(ciphertext),StandardCharsets.UTF_8);
  }catch(Exception ex){throw new IllegalStateException("Could not decrypt payment credentials",ex);}
 }

 private byte[] keyBytes() throws Exception{
  try{
   byte[] configured=Base64.getDecoder().decode(encryptionKey);
   if(configured.length==32)return configured;
  }catch(IllegalArgumentException ignored){}
  return MessageDigest.getInstance("SHA-256").digest(encryptionKey.getBytes(StandardCharsets.UTF_8));
 }
}
