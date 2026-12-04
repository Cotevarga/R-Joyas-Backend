package cl.rjoyas.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name="products")
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(unique=true,nullable=false) private String sku;
 @Column(unique=true,nullable=false) private String slug;
 @Column(nullable=false) private String title;
 private String category,material;
 @Column(name="weight_grams") private BigDecimal weightGrams;
 @Column(name="cost_price") private BigDecimal costPrice;
 @Column(nullable=false) private BigDecimal price;
 @Column(name="discount_percent") private Integer discountPercent=0;
 private Integer stock=0;
 private String status,imageUrl;
 @Column(columnDefinition="TEXT") private String description;
 @Column(name="allow_engraving") private Boolean allowEngraving=false;
 @Column(name="sizes_available",columnDefinition="TEXT") private String sizesAvailable="[]";
 @Column(columnDefinition="TEXT") private String gallery="[]";
 @Column(name="created_at") @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public String getSku(){return sku;} public void setSku(String v){sku=v;}
 public String getSlug(){return slug;} public void setSlug(String v){slug=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getCategory(){return category;} public void setCategory(String v){category=v;} public String getMaterial(){return material;} public void setMaterial(String v){material=v;}
 public BigDecimal getWeightGrams(){return weightGrams;} public void setWeightGrams(BigDecimal v){weightGrams=v;} public BigDecimal getCostPrice(){return costPrice;} public void setCostPrice(BigDecimal v){costPrice=v;}
 public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;} public Integer getDiscountPercent(){return discountPercent;} public void setDiscountPercent(Integer v){discountPercent=v;}
 public Integer getStock(){return stock;} public void setStock(Integer v){stock=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getImageUrl(){return imageUrl;} public void setImageUrl(String v){imageUrl=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public Boolean getAllowEngraving(){return allowEngraving;} public void setAllowEngraving(Boolean v){allowEngraving=v;} public String getSizesAvailable(){return sizesAvailable;} public void setSizesAvailable(String v){sizesAvailable=v;}
 public String getGallery(){return gallery;} public void setGallery(String v){gallery=v;} public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
