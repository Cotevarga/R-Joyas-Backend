package cl.rjoyas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name="shipping_config")
public class StoreLogisticsConfig {
 @Id private Long id=1L;
 @Column(name="shipping_enabled",nullable=false) private boolean shippingEnabled=true;
 @Column(name="vat_enabled",nullable=false) private boolean vatEnabled=true;
 @Column(name="vat_rate_percent",nullable=false,precision=5,scale=2) private BigDecimal vatRatePercent=new BigDecimal("19.00");
 @Column(name="pay_on_receipt_enabled",nullable=false) private boolean payOnReceiptEnabled=false;
 public Long getId(){return id;} public void setId(Long value){id=value;}
 public boolean isShippingEnabled(){return shippingEnabled;} public void setShippingEnabled(boolean value){shippingEnabled=value;}
 public boolean isVatEnabled(){return vatEnabled;} public void setVatEnabled(boolean value){vatEnabled=value;}
 public BigDecimal getVatRatePercent(){return vatRatePercent;} public void setVatRatePercent(BigDecimal value){vatRatePercent=value;}
 public boolean isPayOnReceiptEnabled(){return payOnReceiptEnabled;} public void setPayOnReceiptEnabled(boolean value){payOnReceiptEnabled=value;}
}
