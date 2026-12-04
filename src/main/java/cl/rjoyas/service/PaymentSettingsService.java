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
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class PaymentSettingsService {
 private final PaymentSettingsRepository repository;
 private final SecureRandom secureRandom=new SecureRandom();
 @Value("${app.payment.encryption-key:}") private String encryptionKey;
 @Value("${FLOW_API_KEY:}") private String fallbackApiKey;
 @Value("${FLOW_SECRET_KEY:}") private String fallbackSecretKey;
 @Value("${FLOW_ENVIRONMENT:SANDBOX}") private String fallbackEnvironment;
 @Value("${TRANSBANK_COMMERCE_CODE:}") private String fallbackTransbankCommerceCode;
 @Value("${TRANSBANK_API_KEY:}") private String fallbackTransbankApiKey;
 @Value("${MERCADOPAGO_PUBLIC_KEY:}") private String fallbackMercadoPagoPublicKey;
 @Value("${MERCADOPAGO_ACCESS_TOKEN:}") private String fallbackMercadoPagoAccessToken;
 @Value("${MERCADOPAGO_WEBHOOK_SECRET:}") private String fallbackMercadoPagoWebhookSecret;

 public PaymentSettingsService(PaymentSettingsRepository repository){this.repository=repository;}

 public record SettingsRequest(
  String apiKey,String secretKey,String environment,String businessEmail,String bankAccountDetails,
  Boolean flowEnabled,Boolean webpayEnabled,String transbankCommerceCode,String transbankApiKey,
  Boolean bankTransferEnabled,String bankName,String bankAccountType,String bankAccountNumber,String bankAccountRut,
  String bankAccountHolder,String receiptEmail,String bankTransferInstructions,
  Boolean whatsappEnabled,String whatsappNumber,String whatsappMessage,
  Boolean mercadoPagoEnabled,String mercadoPagoPublicKey,String mercadoPagoAccessToken,
  Boolean clearApiKey,Boolean clearSecretKey,Boolean clearTransbankApiKey,Boolean clearMercadoPagoAccessToken) {
  public SettingsRequest(String apiKey,String secretKey,String environment,String businessEmail,String bankAccountDetails,
                         boolean clearApiKey,boolean clearSecretKey) {
   this(apiKey,secretKey,environment,businessEmail,bankAccountDetails,true,null,null,null,null,
    null,null,null,null,null,null,null,false,null,null,false,null,null,
    clearApiKey,clearSecretKey,false,false);
  }
 }

 public record SettingsView(
  boolean apiKeyConfigured,boolean secretKeyConfigured,String environment,String baseUrl,String businessEmail,
  boolean flowEnabled,boolean webpayEnabled,boolean transbankConfigured,String transbankCommerceCode,
  boolean bankTransferEnabled,String bankName,String bankAccountType,String bankAccountNumber,String bankAccountRut,
  String bankAccountHolder,String receiptEmail,String bankTransferInstructions,String bankAccountDetails,
  boolean whatsappEnabled,String whatsappNumber,String whatsappMessage,
  boolean mercadoPagoEnabled,boolean mercadoPagoConfigured,String mercadoPagoPublicKey) {}

 public record FlowCredentials(String apiKey,String secretKey,String environment,String baseUrl){
  public boolean configured(){return apiKey!=null&&!apiKey.isBlank()&&secretKey!=null&&!secretKey.isBlank();}
 }
 public record TransbankCredentials(String commerceCode,String apiKey){
  public boolean configured(){return commerceCode!=null&&!commerceCode.isBlank()&&apiKey!=null&&!apiKey.isBlank();}
 }

 @Transactional(readOnly=true)
 public SettingsView getSettings(){
  PaymentSettings stored=repository.findById(1L).orElse(null);
  FlowCredentials flow=resolveCredentials(stored);
  TransbankCredentials transbank=resolveTransbankCredentials(stored);
  String mercadoToken=resolveMercadoPagoAccessToken(stored);
  boolean bankEnabled=stored!=null&&(stored.getBankTransferEnabled()==null
   ?!blank(bankDetails(stored)):Boolean.TRUE.equals(stored.getBankTransferEnabled()));
  return new SettingsView(
   !blank(flow.apiKey()),!blank(flow.secretKey()),flow.environment(),flow.baseUrl(),
   stored==null?null:stored.getBusinessEmail(),
   stored==null||stored.getFlowEnabled()==null||Boolean.TRUE.equals(stored.getFlowEnabled()),
   stored==null?transbank.configured():stored.getWebpayEnabled()==null?transbank.configured():Boolean.TRUE.equals(stored.getWebpayEnabled()),
   transbank.configured(),transbank.commerceCode(),bankEnabled,
   stored==null?null:stored.getBankName(),stored==null?null:stored.getBankAccountType(),
   stored==null?null:stored.getBankAccountNumber(),stored==null?null:stored.getBankAccountRut(),
   stored==null?null:stored.getBankAccountHolder(),stored==null?null:stored.getReceiptEmail(),
   stored==null?null:stored.getBankTransferInstructions(),stored==null?null:bankDetails(stored),
   stored!=null&&Boolean.TRUE.equals(stored.getWhatsappEnabled()),
   stored==null?null:stored.getWhatsappNumber(),stored==null?null:stored.getWhatsappMessage(),
   stored!=null&&Boolean.TRUE.equals(stored.getMercadoPagoEnabled()),!blank(mercadoToken),
   stored!=null&&!blank(stored.getMercadoPagoPublicKey())?stored.getMercadoPagoPublicKey():fallbackMercadoPagoPublicKey);
 }

 @Transactional
 public SettingsView saveSettings(SettingsRequest request){
  if(request==null||request.environment()==null||!request.environment().matches("(?i)SANDBOX|PRODUCTION"))
   throw new IllegalArgumentException("Entorno Flow inválido");
  PaymentSettings stored=repository.findById(1L).orElseGet(PaymentSettings::new);
  stored.setId(1L);
  if(Boolean.TRUE.equals(request.clearApiKey()))stored.setFlowApiKeyEncrypted(null);
  else if(!blank(request.apiKey()))stored.setFlowApiKeyEncrypted(encrypt(request.apiKey()));
  if(Boolean.TRUE.equals(request.clearSecretKey()))stored.setFlowSecretKeyEncrypted(null);
  else if(!blank(request.secretKey()))stored.setFlowSecretKeyEncrypted(encrypt(request.secretKey()));
  if(Boolean.TRUE.equals(request.clearTransbankApiKey()))stored.setTransbankApiKeyEncrypted(null);
  else if(!blank(request.transbankApiKey()))stored.setTransbankApiKeyEncrypted(encrypt(request.transbankApiKey()));
  if(Boolean.TRUE.equals(request.clearMercadoPagoAccessToken()))stored.setMercadoPagoAccessTokenEncrypted(null);
  else if(!blank(request.mercadoPagoAccessToken()))stored.setMercadoPagoAccessTokenEncrypted(encrypt(request.mercadoPagoAccessToken()));

  stored.setEnvironment(request.environment().toUpperCase(Locale.ROOT));
  stored.setBusinessEmail(request.businessEmail());
  stored.setFlowEnabled(request.flowEnabled()==null?stored.getFlowEnabled()==null||stored.getFlowEnabled():request.flowEnabled());
  stored.setWebpayEnabled(request.webpayEnabled()==null?stored.getWebpayEnabled()==null?false:stored.getWebpayEnabled():request.webpayEnabled());
  if(!blank(request.transbankCommerceCode()))stored.setTransbankCommerceCode(request.transbankCommerceCode().trim());
  else if(request.transbankCommerceCode()!=null)stored.setTransbankCommerceCode(null);
  stored.setBankName(request.bankName());
  stored.setBankAccountType(request.bankAccountType());
  stored.setBankAccountNumber(request.bankAccountNumber());
  stored.setBankAccountRut(request.bankAccountRut());
  stored.setBankAccountHolder(request.bankAccountHolder());
  stored.setReceiptEmail(request.receiptEmail());
  stored.setBankTransferInstructions(request.bankTransferInstructions());
  stored.setBankAccountDetails(blank(request.bankAccountDetails())?null:request.bankAccountDetails().trim());
  boolean transferDetailsPresent=!blank(request.bankAccountDetails())||!blank(request.bankName())
   ||!blank(request.bankAccountNumber())||!blank(request.bankAccountHolder())||!blank(request.bankAccountRut());
  stored.setBankTransferEnabled(request.bankTransferEnabled()==null
   ?stored.getBankTransferEnabled()==null?transferDetailsPresent:stored.getBankTransferEnabled()
   :request.bankTransferEnabled());
  stored.setWhatsappEnabled(Boolean.TRUE.equals(request.whatsappEnabled()));
  stored.setWhatsappNumber(request.whatsappNumber());
  stored.setWhatsappMessage(request.whatsappMessage());
  stored.setMercadoPagoEnabled(Boolean.TRUE.equals(request.mercadoPagoEnabled()));
  stored.setMercadoPagoPublicKey(request.mercadoPagoPublicKey());
  repository.save(stored);
  return getSettings();
 }

 @Transactional(readOnly=true)
 public FlowCredentials resolveCredentials(){
  return resolveCredentials(repository.findById(1L).orElse(null));
 }

 @Transactional(readOnly=true)
 public TransbankCredentials resolveTransbankCredentials(PaymentSettings stored){
  PaymentSettings settings=stored==null?repository.findById(1L).orElse(null):stored;
  String commerceCode=settings==null||blank(settings.getTransbankCommerceCode())
   ?fallbackTransbankCommerceCode:settings.getTransbankCommerceCode();
  String apiKey=settings==null||blank(settings.getTransbankApiKeyEncrypted())
   ?fallbackTransbankApiKey:decrypt(settings.getTransbankApiKeyEncrypted());
  return new TransbankCredentials(commerceCode,apiKey);
 }

 @Transactional(readOnly=true)
 public TransbankCredentials resolveTransbankCredentials(){
  return resolveTransbankCredentials(repository.findById(1L).orElse(null));
 }

 @Transactional(readOnly=true)
 public String resolveMercadoPagoAccessToken(){
  return resolveMercadoPagoAccessToken(repository.findById(1L).orElse(null));
 }

 @Transactional(readOnly=true)
 public String mercadoPagoWebhookSecret(){return fallbackMercadoPagoWebhookSecret;}

 @Transactional(readOnly=true)
 public String mercadoPagoPublicKey(){
  PaymentSettings stored=repository.findById(1L).orElse(null);
  return stored==null||blank(stored.getMercadoPagoPublicKey())?fallbackMercadoPagoPublicKey:stored.getMercadoPagoPublicKey();
 }

 @Transactional(readOnly=true)
 public boolean isFlowEnabled(){return getSettings().flowEnabled();}
 @Transactional(readOnly=true)
 public boolean isWebpayEnabled(){return getSettings().webpayEnabled();}

 private String resolveMercadoPagoAccessToken(PaymentSettings stored){
  return stored==null||blank(stored.getMercadoPagoAccessTokenEncrypted())
   ?fallbackMercadoPagoAccessToken:decrypt(stored.getMercadoPagoAccessTokenEncrypted());
 }

 private FlowCredentials resolveCredentials(PaymentSettings stored){
  String apiKey=stored==null||stored.getFlowApiKeyEncrypted()==null?fallbackApiKey:decrypt(stored.getFlowApiKeyEncrypted());
  String secretKey=stored==null||stored.getFlowSecretKeyEncrypted()==null?fallbackSecretKey:decrypt(stored.getFlowSecretKeyEncrypted());
  String environment=stored==null||stored.getEnvironment()==null?fallbackEnvironment:stored.getEnvironment();
  boolean production="PRODUCTION".equalsIgnoreCase(environment);
  return new FlowCredentials(apiKey,secretKey,environment,production?"https://www.flow.cl/api":"https://sandbox.flow.cl/api");
 }

 private String bankDetails(PaymentSettings stored){
  List<String> lines=new ArrayList<>();
  if(!blank(stored.getBankName()))lines.add("Banco: "+stored.getBankName());
  if(!blank(stored.getBankAccountType()))lines.add("Tipo de cuenta: "+stored.getBankAccountType());
  if(!blank(stored.getBankAccountNumber()))lines.add("Número de cuenta: "+stored.getBankAccountNumber());
  if(!blank(stored.getBankAccountRut()))lines.add("RUT: "+stored.getBankAccountRut());
  if(!blank(stored.getBankAccountHolder()))lines.add("Titular: "+stored.getBankAccountHolder());
  if(!blank(stored.getReceiptEmail()))lines.add("Correo de comprobante: "+stored.getReceiptEmail());
  if(!blank(stored.getBankTransferInstructions()))lines.add(stored.getBankTransferInstructions());
  return lines.isEmpty()?stored.getBankAccountDetails():String.join("\n",lines);
 }

 private boolean blank(String value){return value==null||value.isBlank();}
 private String encrypt(String value){
  if(encryptionKey==null||encryptionKey.isBlank())
   throw new IllegalStateException("Configure PAYMENT_SETTINGS_ENCRYPTION_KEY before saving payment secrets");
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
   throw new IllegalStateException("Configure PAYMENT_SETTINGS_ENCRYPTION_KEY to use stored payment credentials");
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
  try{byte[] configured=Base64.getDecoder().decode(encryptionKey);if(configured.length==32)return configured;}
  catch(IllegalArgumentException ignored){}
  return MessageDigest.getInstance("SHA-256").digest(encryptionKey.getBytes(StandardCharsets.UTF_8));
 }
}
