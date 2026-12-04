package cl.rjoyas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="payment_settings")
public class PaymentSettings {
 @Id private Long id=1L;
 @Column(name="flow_api_key_encrypted",length=2048) private String flowApiKeyEncrypted;
 @Column(name="flow_secret_key_encrypted",length=2048) private String flowSecretKeyEncrypted;
 @Column(nullable=false,length=16) private String environment="SANDBOX";
 @Column(name="business_email") private String businessEmail;
 @Column(name="bank_account_details",length=1000) private String bankAccountDetails;
 @Column(name="flow_enabled") private Boolean flowEnabled=true;
 @Column(name="webpay_enabled") private Boolean webpayEnabled=false;
 @Column(name="transbank_commerce_code") private String transbankCommerceCode;
 @Column(name="transbank_api_key_encrypted",length=2048) private String transbankApiKeyEncrypted;
 @Column(name="bank_transfer_enabled") private Boolean bankTransferEnabled=false;
 @Column(name="bank_name") private String bankName;
 @Column(name="bank_account_type") private String bankAccountType;
 @Column(name="bank_account_number") private String bankAccountNumber;
 @Column(name="bank_account_rut") private String bankAccountRut;
 @Column(name="bank_account_holder") private String bankAccountHolder;
 @Column(name="receipt_email") private String receiptEmail;
 @Column(name="bank_transfer_instructions",length=1000) private String bankTransferInstructions;
 @Column(name="whatsapp_enabled") private Boolean whatsappEnabled=false;
 @Column(name="whatsapp_number") private String whatsappNumber;
 @Column(name="whatsapp_message",length=1000) private String whatsappMessage;
 @Column(name="mercado_pago_enabled") private Boolean mercadoPagoEnabled=false;
 @Column(name="mercado_pago_public_key") private String mercadoPagoPublicKey;
 @Column(name="mercado_pago_access_token_encrypted",length=2048) private String mercadoPagoAccessTokenEncrypted;
 public Long getId(){return id;} public void setId(Long value){id=value;}
 public String getFlowApiKeyEncrypted(){return flowApiKeyEncrypted;} public void setFlowApiKeyEncrypted(String value){flowApiKeyEncrypted=value;}
 public String getFlowSecretKeyEncrypted(){return flowSecretKeyEncrypted;} public void setFlowSecretKeyEncrypted(String value){flowSecretKeyEncrypted=value;}
 public String getEnvironment(){return environment;} public void setEnvironment(String value){environment=value;}
 public String getBusinessEmail(){return businessEmail;} public void setBusinessEmail(String value){businessEmail=value;}
 public String getBankAccountDetails(){return bankAccountDetails;} public void setBankAccountDetails(String value){bankAccountDetails=value;}
 public Boolean getFlowEnabled(){return flowEnabled;} public void setFlowEnabled(Boolean value){flowEnabled=value;}
 public Boolean getWebpayEnabled(){return webpayEnabled;} public void setWebpayEnabled(Boolean value){webpayEnabled=value;}
 public String getTransbankCommerceCode(){return transbankCommerceCode;} public void setTransbankCommerceCode(String value){transbankCommerceCode=value;}
 public String getTransbankApiKeyEncrypted(){return transbankApiKeyEncrypted;} public void setTransbankApiKeyEncrypted(String value){transbankApiKeyEncrypted=value;}
 public Boolean getBankTransferEnabled(){return bankTransferEnabled;} public void setBankTransferEnabled(Boolean value){bankTransferEnabled=value;}
 public String getBankName(){return bankName;} public void setBankName(String value){bankName=value;}
 public String getBankAccountType(){return bankAccountType;} public void setBankAccountType(String value){bankAccountType=value;}
 public String getBankAccountNumber(){return bankAccountNumber;} public void setBankAccountNumber(String value){bankAccountNumber=value;}
 public String getBankAccountRut(){return bankAccountRut;} public void setBankAccountRut(String value){bankAccountRut=value;}
 public String getBankAccountHolder(){return bankAccountHolder;} public void setBankAccountHolder(String value){bankAccountHolder=value;}
 public String getReceiptEmail(){return receiptEmail;} public void setReceiptEmail(String value){receiptEmail=value;}
 public String getBankTransferInstructions(){return bankTransferInstructions;} public void setBankTransferInstructions(String value){bankTransferInstructions=value;}
 public Boolean getWhatsappEnabled(){return whatsappEnabled;} public void setWhatsappEnabled(Boolean value){whatsappEnabled=value;}
 public String getWhatsappNumber(){return whatsappNumber;} public void setWhatsappNumber(String value){whatsappNumber=value;}
 public String getWhatsappMessage(){return whatsappMessage;} public void setWhatsappMessage(String value){whatsappMessage=value;}
 public Boolean getMercadoPagoEnabled(){return mercadoPagoEnabled;} public void setMercadoPagoEnabled(Boolean value){mercadoPagoEnabled=value;}
 public String getMercadoPagoPublicKey(){return mercadoPagoPublicKey;} public void setMercadoPagoPublicKey(String value){mercadoPagoPublicKey=value;}
 public String getMercadoPagoAccessTokenEncrypted(){return mercadoPagoAccessTokenEncrypted;} public void setMercadoPagoAccessTokenEncrypted(String value){mercadoPagoAccessTokenEncrypted=value;}
}
