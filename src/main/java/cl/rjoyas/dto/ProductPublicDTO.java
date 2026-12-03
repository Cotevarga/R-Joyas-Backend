package cl.rjoyas.dto;
import java.math.BigDecimal;
public record ProductPublicDTO(Long id,String sku,String slug,String title,String category,String material,BigDecimal weightGrams,
 BigDecimal price,Integer discountPercent,Integer stock,String status,String imageUrl,String description,String sizesAvailable,Boolean allowEngraving) {}
