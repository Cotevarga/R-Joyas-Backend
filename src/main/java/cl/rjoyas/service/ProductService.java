package cl.rjoyas.service;
import cl.rjoyas.dto.*;
import cl.rjoyas.entity.Product;
import cl.rjoyas.repository.ProductRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.math.*;
import java.util.*;
@Service
public class ProductService {
 private final ProductRepository repository;
 public ProductService(ProductRepository repository){this.repository=repository;}
 public List<ProductPublicDTO> publicList(){return repository.findAll(Sort.by("category","title")).stream()
  .filter(product->!"Inactivo".equalsIgnoreCase(product.getStatus())).map(this::publicDto).toList();}
 public ProductPublicDTO publicBySlug(String slug){return repository.findBySlug(slug)
  .filter(product->!"Inactivo".equalsIgnoreCase(product.getStatus()))
  .map(this::publicDto).orElseThrow(()->new NoSuchElementException("Joya no encontrada")); }
 public List<ProductPublicDTO> recommendations(){return publicList().stream().filter(p->p.stock()!=null&&p.stock()>0).limit(8).toList();}
 public List<ProductAdminDTO> adminList(){return repository.findAll(Sort.by("sku")).stream().map(this::adminDto).toList();}
 public ProductAdminDTO adminSave(ProductAdminDTO dto){
  if(dto.sku()==null||dto.sku().isBlank()||dto.title()==null||dto.title().isBlank())
   throw new IllegalArgumentException("SKU y nombre son obligatorios");
  if(dto.price()==null||dto.price().signum()<0||dto.costPrice()==null||dto.costPrice().signum()<0)
   throw new IllegalArgumentException("Costo y precio deben ser valores no negativos");
  if(dto.stock()!=null&&dto.stock()<0)throw new IllegalArgumentException("El stock no puede ser negativo");
  if(dto.weightGrams()!=null&&dto.weightGrams().signum()<0)throw new IllegalArgumentException("El peso no puede ser negativo");
  if(dto.discountPercent()!=null&&(dto.discountPercent()<0||dto.discountPercent()>100))
   throw new IllegalArgumentException("El descuento debe estar entre 0 y 100");
  Product p= dto.id()==null ? new Product() : repository.findById(dto.id()).orElseThrow(()->new NoSuchElementException("Joya no encontrada"));
  p.setSku(dto.sku()); p.setSlug(dto.slug()==null||dto.slug().isBlank()?slug(dto.sku()+"-"+dto.title()):dto.slug());
  p.setTitle(dto.title()); p.setCategory(dto.category()); p.setCostPrice(dto.costPrice()); p.setPrice(dto.price());
  p.setDiscountPercent(dto.discountPercent()==null?0:dto.discountPercent()); p.setStock(dto.stock()==null?0:dto.stock());
  p.setWeightGrams(dto.weightGrams());
  p.setStatus(dto.status()==null||dto.status().isBlank()?(p.getStock()>0?"Activo":"Agotado"):dto.status().trim());
  p.setImageUrl(dto.imageUrl()); p.setDescription(dto.description());
  p.setMaterial("Plata Nacional 925");
  return adminDto(repository.save(p));
 }
 public void adminDelete(Long id){repository.delete(repository.findById(id).orElseThrow(()->new NoSuchElementException("Joya no encontrada")));}
 private String slug(String value){return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");}
 private ProductPublicDTO publicDto(Product p){return new ProductPublicDTO(p.getId(),p.getSku(),p.getSlug(),p.getTitle(),p.getCategory(),p.getMaterial(),p.getWeightGrams(),p.getPrice(),p.getDiscountPercent(),p.getStock(),p.getStatus(),p.getImageUrl(),p.getDescription(),p.getSizesAvailable(),p.getAllowEngraving());}
 private ProductAdminDTO adminDto(Product p){
  BigDecimal profit=p.getPrice()==null||p.getCostPrice()==null?BigDecimal.ZERO:p.getPrice().subtract(p.getCostPrice());
  BigDecimal margin=p.getCostPrice()==null||p.getCostPrice().signum()==0?BigDecimal.ZERO:profit.multiply(new BigDecimal("100")).divide(p.getCostPrice(),2,RoundingMode.HALF_UP);
  return new ProductAdminDTO(p.getId(),p.getSku(),p.getSlug(),p.getTitle(),p.getCategory(),p.getCostPrice(),p.getPrice(),profit,margin,p.getDiscountPercent(),p.getStock(),p.getStatus(),p.getImageUrl(),p.getDescription(),p.getWeightGrams());
 }
}
