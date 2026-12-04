package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="order_items")
public class OrderLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="order_id",nullable=false) private PurchaseOrder order;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="product_id",nullable=false) private Product product;
 @Column(name="product_title",nullable=false) private String productTitle;
 @Column(name="product_sku",nullable=false) private String productSku;
 @Column(nullable=false) private Integer quantity;
 @Column(name="unit_price",nullable=false) private BigDecimal unitPrice;
 @Column(name="unit_cost") private BigDecimal unitCost;
 @Column(name="discount_percent",nullable=false) private Integer discountPercent=0;
 @Column(name="selected_size") private String selectedSize;
 @Column(name="engraving_text") private String engravingText;
 @Column(nullable=false) private BigDecimal subtotal;
 public Long getId(){return id;} public PurchaseOrder getOrder(){return order;} public void setOrder(PurchaseOrder v){order=v;}
 public Product getProduct(){return product;} public void setProduct(Product v){product=v;}
 public String getProductTitle(){return productTitle;} public void setProductTitle(String v){productTitle=v;}
 public String getProductSku(){return productSku;} public void setProductSku(String v){productSku=v;}
 public Integer getQuantity(){return quantity;} public void setQuantity(Integer v){quantity=v;}
 public BigDecimal getUnitPrice(){return unitPrice;} public void setUnitPrice(BigDecimal v){unitPrice=v;}
 public BigDecimal getUnitCost(){return unitCost;} public void setUnitCost(BigDecimal v){unitCost=v;}
 public Integer getDiscountPercent(){return discountPercent;} public void setDiscountPercent(Integer v){discountPercent=v;}
 public String getSelectedSize(){return selectedSize;} public void setSelectedSize(String v){selectedSize=v;}
 public String getEngravingText(){return engravingText;} public void setEngravingText(String v){engravingText=v;}
 public BigDecimal getSubtotal(){return subtotal;} public void setSubtotal(BigDecimal v){subtotal=v;}
}
