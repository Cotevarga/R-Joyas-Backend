package cl.rjoyas.dto;
import java.math.BigDecimal;
public record ProductAdminDTO(Long id,String sku,String slug,String title,String category,BigDecimal costPrice,BigDecimal price,
 BigDecimal profit,BigDecimal profitMarginPercent,Integer discountPercent,Integer stock,String status,String imageUrl,String description) {}
