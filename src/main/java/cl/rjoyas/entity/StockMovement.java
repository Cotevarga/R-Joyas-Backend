package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements", indexes = {
 @Index(name = "idx_stock_movement_product_created", columnList = "product_id,created_at"),
 @Index(name = "idx_stock_movement_reference", columnList = "reference_code")
})
public class StockMovement {
 @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @Column(name = "product_id", nullable = false) private Long productId;
 @Column(name = "product_sku", nullable = false) private String productSku;
 @Column(name = "product_title", nullable = false) private String productTitle;
 @Column(name = "quantity_change", nullable = false) private Integer quantityChange;
 @Column(name = "stock_before", nullable = false) private Integer stockBefore;
 @Column(name = "stock_after", nullable = false) private Integer stockAfter;
 @Column(name = "movement_type", nullable = false, length = 40) private String movementType;
 @Column(name = "reference_code", length = 100) private String referenceCode;
 @Column(name = "actor", nullable = false, length = 200) private String actor;
 @Column(name = "note", length = 1000) private String note;
 @Column(name = "created_at", nullable = false)
 @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss", timezone = "America/Santiago")
 private LocalDateTime createdAt = LocalDateTime.now();

 public Long getId() { return id; }
 public Long getProductId() { return productId; }
 public void setProductId(Long value) { productId = value; }
 public String getProductSku() { return productSku; }
 public void setProductSku(String value) { productSku = value; }
 public String getProductTitle() { return productTitle; }
 public void setProductTitle(String value) { productTitle = value; }
 public Integer getQuantityChange() { return quantityChange; }
 public void setQuantityChange(Integer value) { quantityChange = value; }
 public Integer getStockBefore() { return stockBefore; }
 public void setStockBefore(Integer value) { stockBefore = value; }
 public Integer getStockAfter() { return stockAfter; }
 public void setStockAfter(Integer value) { stockAfter = value; }
 public String getMovementType() { return movementType; }
 public void setMovementType(String value) { movementType = value; }
 public String getReferenceCode() { return referenceCode; }
 public void setReferenceCode(String value) { referenceCode = value; }
 public String getActor() { return actor; }
 public void setActor(String value) { actor = value; }
 public String getNote() { return note; }
 public void setNote(String value) { note = value; }
 public LocalDateTime getCreatedAt() { return createdAt; }
 public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
