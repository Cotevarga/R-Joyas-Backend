package cl.rjoyas.controller;
import cl.rjoyas.dto.*;
import cl.rjoyas.service.ProductService;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1")
public class ProductController {
 private final ProductService service;
 public ProductController(ProductService service){this.service=service;}
 @GetMapping("/products") public List<ProductPublicDTO> list(){return service.publicList();}
 @GetMapping("/products/recommendations") public List<ProductPublicDTO> recommendations(){return service.recommendations();}
 @GetMapping("/products/{slug}") public ProductPublicDTO detail(@PathVariable String slug){return service.publicBySlug(slug);}
 @GetMapping("/admin/products") @PreAuthorize("hasRole('ADMIN')") public List<ProductAdminDTO> adminList(){return service.adminList();}
 @PostMapping("/admin/products") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<ProductAdminDTO> create(@RequestBody ProductAdminDTO dto,Authentication authentication){return ResponseEntity.status(HttpStatus.CREATED).body(service.adminSave(dto,authentication.getName()));}
 @PutMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") public ProductAdminDTO update(@PathVariable Long id,@RequestBody ProductAdminDTO dto,Authentication authentication){return service.adminSave(new ProductAdminDTO(id,dto.sku(),dto.slug(),dto.title(),dto.category(),dto.costPrice(),dto.price(),dto.profit(),dto.profitMarginPercent(),dto.discountPercent(),dto.stock(),dto.status(),dto.imageUrl(),dto.description(),dto.weightGrams()),authentication.getName());}
 public record StockAdjustmentRequest(Integer delta,String reason){}
 @PatchMapping("/admin/products/{id}/stock") @PreAuthorize("hasRole('ADMIN')") public ProductAdminDTO adjustStock(@PathVariable Long id,@RequestBody StockAdjustmentRequest request,Authentication authentication){
  if(request.delta()==null)throw new IllegalArgumentException("Indique la cantidad del ajuste");
  return service.adjustStock(id,request.delta(),request.reason(),authentication.getName());
 }
 @DeleteMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<Void> delete(@PathVariable Long id,Authentication authentication){service.adminDelete(id,authentication.getName());return ResponseEntity.noContent().build();}
}
