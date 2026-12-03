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
 public Long getId(){return id;} public void setId(Long value){id=value;}
 public String getFlowApiKeyEncrypted(){return flowApiKeyEncrypted;} public void setFlowApiKeyEncrypted(String value){flowApiKeyEncrypted=value;}
 public String getFlowSecretKeyEncrypted(){return flowSecretKeyEncrypted;} public void setFlowSecretKeyEncrypted(String value){flowSecretKeyEncrypted=value;}
 public String getEnvironment(){return environment;} public void setEnvironment(String value){environment=value;}
 public String getBusinessEmail(){return businessEmail;} public void setBusinessEmail(String value){businessEmail=value;}
 public String getBankAccountDetails(){return bankAccountDetails;} public void setBankAccountDetails(String value){bankAccountDetails=value;}
}
