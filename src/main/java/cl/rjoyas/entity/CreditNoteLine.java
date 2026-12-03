package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="credit_note_items")
public class CreditNoteLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="credit_note_id",nullable=false) private CreditNote creditNote;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="order_item_id",nullable=false) private OrderLine orderLine;
 @Column(name="product_sku",nullable=false) private String productSku;
 @Column(name="product_title",nullable=false) private String productTitle;
 @Column(nullable=false) private Integer quantity;
 @Column(name="unit_refund",nullable=false) private BigDecimal unitRefund;
 @Column(nullable=false) private BigDecimal subtotal;
 public Long getId(){return id;} public CreditNote getCreditNote(){return creditNote;} public void setCreditNote(CreditNote v){creditNote=v;}
 public OrderLine getOrderLine(){return orderLine;} public void setOrderLine(OrderLine v){orderLine=v;}
 public String getProductSku(){return productSku;} public void setProductSku(String v){productSku=v;}
 public String getProductTitle(){return productTitle;} public void setProductTitle(String v){productTitle=v;}
 public Integer getQuantity(){return quantity;} public void setQuantity(Integer v){quantity=v;}
 public BigDecimal getUnitRefund(){return unitRefund;} public void setUnitRefund(BigDecimal v){unitRefund=v;}
 public BigDecimal getSubtotal(){return subtotal;} public void setSubtotal(BigDecimal v){subtotal=v;}
}
