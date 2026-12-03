package cl.rjoyas.controller;
import cl.rjoyas.dto.*;
import cl.rjoyas.service.ProductService;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"})
public class ProductController {
 private final ProductService service;
 public ProductController(ProductService service){this.service=service;}
 @GetMapping("/products") public List<ProductPublicDTO> list(){return service.publicList();}
 @GetMapping("/products/recommendations") public List<ProductPublicDTO> recommendations(){return service.recommendations();}
 @GetMapping("/products/{slug}") public ProductPublicDTO detail(@PathVariable String slug){return service.publicBySlug(slug);}
 @GetMapping("/admin/products") @PreAuthorize("hasRole('ADMIN')") public List<ProductAdminDTO> adminList(){return service.adminList();}
 @PostMapping("/admin/products") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<ProductAdminDTO> create(@RequestBody ProductAdminDTO dto){return ResponseEntity.status(HttpStatus.CREATED).body(service.adminSave(dto));}
 @PutMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") public ProductAdminDTO update(@PathVariable Long id,@RequestBody ProductAdminDTO dto){return service.adminSave(new ProductAdminDTO(id,dto.sku(),dto.slug(),dto.title(),dto.category(),dto.costPrice(),dto.price(),dto.profit(),dto.profitMarginPercent(),dto.discountPercent(),dto.stock(),dto.status(),dto.imageUrl(),dto.description(),dto.weightGrams()));}
 @DeleteMapping("/admin/products/{id}") @PreAuthorize("hasRole('ADMIN')") public ResponseEntity<Void> delete(@PathVariable Long id){service.adminDelete(id);return ResponseEntity.noContent().build();}
}
