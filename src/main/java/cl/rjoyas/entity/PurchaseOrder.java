package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="orders")
public class PurchaseOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="sale_code",unique=true,nullable=false) private String saleCode;
 @Column(name="receipt_token",unique=true) private String receiptToken;
 @Column(name="buyer_name",nullable=false) private String buyerName;
 @Column(name="buyer_email",nullable=false) private String buyerEmail;
 @Column(name="buyer_phone") private String buyerPhone;
 @Column(name="buyer_rut") private String buyerRut;
 @Column(name="shipping_address") private String shippingAddress;
 private String region;
 private String commune;
 @Column(name="delivery_method",nullable=false) private String deliveryMethod="DESPACHO";
 @Column(name="shipping_cost",nullable=false) private BigDecimal shippingCost=BigDecimal.ZERO;
 @Column(name="net_amount",nullable=false) private BigDecimal netAmount=BigDecimal.ZERO;
 @Column(name="tax_amount",nullable=false) private BigDecimal taxAmount=BigDecimal.ZERO;
 @Column(name="vat_enabled",nullable=false) private boolean vatEnabled=true;
 @Column(name="vat_rate_percent",nullable=false,precision=5,scale=2) private BigDecimal vatRatePercent=new BigDecimal("19.00");
 @Column(name="total_amount",nullable=false) private BigDecimal totalAmount;
 @Column(name="payment_method",nullable=false) private String paymentMethod="FLOW";
 @Column(name="flow_token",nullable=false) private String flowToken;
 @Column(name="flow_order") private String flowOrder;
 @Column(nullable=false) private String status="pendiente_pago";
 @Column(name="paid_at") @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime paidAt;
 @Column(name="created_at",nullable=false) @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime createdAt=LocalDateTime.now();
 @Column(name="reservation_expires_at") @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime reservationExpiresAt;
 @Column(name="payment_reviewed_at") @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime paymentReviewedAt;
 @Column(name="payment_reviewed_by") private String paymentReviewedBy;
 @Column(name="payment_review_note",length=1000) private String paymentReviewNote;
 @OneToMany(mappedBy="order",cascade=CascadeType.ALL,orphanRemoval=true)
 private List<OrderLine> items=new ArrayList<>();

 public Long getId(){return id;} public String getSaleCode(){return saleCode;} public void setSaleCode(String v){saleCode=v;}
 public String getReceiptToken(){return receiptToken;} public void setReceiptToken(String v){receiptToken=v;}
 public String getBuyerName(){return buyerName;} public void setBuyerName(String v){buyerName=v;}
 public String getBuyerEmail(){return buyerEmail;} public void setBuyerEmail(String v){buyerEmail=v;}
 public String getBuyerPhone(){return buyerPhone;} public void setBuyerPhone(String v){buyerPhone=v;}
 public String getBuyerRut(){return buyerRut;} public void setBuyerRut(String v){buyerRut=v;}
 public String getShippingAddress(){return shippingAddress;} public void setShippingAddress(String v){shippingAddress=v;}
 public String getRegion(){return region;} public void setRegion(String v){region=v;}
 public String getCommune(){return commune;} public void setCommune(String v){commune=v;}
 public String getDeliveryMethod(){return deliveryMethod;} public void setDeliveryMethod(String v){deliveryMethod=v;}
 public BigDecimal getShippingCost(){return shippingCost;} public void setShippingCost(BigDecimal v){shippingCost=v;}
 public BigDecimal getNetAmount(){return netAmount;} public void setNetAmount(BigDecimal v){netAmount=v;}
 public BigDecimal getTaxAmount(){return taxAmount;} public void setTaxAmount(BigDecimal v){taxAmount=v;}
 public boolean isVatEnabled(){return vatEnabled;} public void setVatEnabled(boolean v){vatEnabled=v;}
 public BigDecimal getVatRatePercent(){return vatRatePercent;} public void setVatRatePercent(BigDecimal v){vatRatePercent=v;}
 public BigDecimal getTotalAmount(){return totalAmount;} public void setTotalAmount(BigDecimal v){totalAmount=v;}
 public String getPaymentMethod(){return paymentMethod;} public void setPaymentMethod(String v){paymentMethod=v;}
 public String getFlowToken(){return flowToken;} public void setFlowToken(String v){flowToken=v;}
 public String getFlowOrder(){return flowOrder;} public void setFlowOrder(String v){flowOrder=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public LocalDateTime getPaidAt(){return paidAt;} public void setPaidAt(LocalDateTime v){paidAt=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
 public LocalDateTime getReservationExpiresAt(){return reservationExpiresAt;} public void setReservationExpiresAt(LocalDateTime v){reservationExpiresAt=v;}
 public LocalDateTime getPaymentReviewedAt(){return paymentReviewedAt;} public void setPaymentReviewedAt(LocalDateTime v){paymentReviewedAt=v;}
 public String getPaymentReviewedBy(){return paymentReviewedBy;} public void setPaymentReviewedBy(String v){paymentReviewedBy=v;}
 public String getPaymentReviewNote(){return paymentReviewNote;} public void setPaymentReviewNote(String v){paymentReviewNote=v;}
 public List<OrderLine> getItems(){return items;}
 public void addItem(OrderLine item){items.add(item);item.setOrder(this);}
}
