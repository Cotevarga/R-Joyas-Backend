package cl.rjoyas.service;
import cl.rjoyas.dto.*;
import cl.rjoyas.entity.Product;
import cl.rjoyas.repository.OrderRepository;
import cl.rjoyas.repository.ProductRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.math.*;
import java.util.*;
@Service
public class ProductService {
 private final ProductRepository repository;
 private final OrderRepository orders;
 private final StockMovementService movements;
 public ProductService(ProductRepository repository,OrderRepository orders,StockMovementService movements){
  this.repository=repository;this.orders=orders;this.movements=movements;
 }
 public List<ProductPublicDTO> publicList(){return repository.findAll(Sort.by("category","title")).stream()
  .filter(product->!"Inactivo".equalsIgnoreCase(product.getStatus())).map(this::publicDto).toList();}
 public ProductPublicDTO publicBySlug(String slug){return repository.findBySlug(slug)
  .filter(product->!"Inactivo".equalsIgnoreCase(product.getStatus()))
  .map(this::publicDto).orElseThrow(()->new NoSuchElementException("Joya no encontrada")); }
 public List<ProductPublicDTO> recommendations(){return publicList().stream().filter(p->p.stock()!=null&&p.stock()>0).limit(8).toList();}
 public List<ProductAdminDTO> adminList(){return repository.findAll(Sort.by("sku")).stream().map(this::adminDto).toList();}
 @Transactional
 public ProductAdminDTO adminSave(ProductAdminDTO dto){return adminSave(dto,"SYSTEM");}

 @Transactional
 public ProductAdminDTO adminSave(ProductAdminDTO dto,String actor){
  if(dto.sku()==null||dto.sku().isBlank()||dto.title()==null||dto.title().isBlank())
   throw new IllegalArgumentException("SKU y nombre son obligatorios");
  if(dto.price()==null||dto.price().signum()<0||dto.costPrice()==null||dto.costPrice().signum()<0)
   throw new IllegalArgumentException("Costo y precio deben ser valores no negativos");
  if(dto.stock()!=null&&dto.stock()<0)throw new IllegalArgumentException("El stock no puede ser negativo");
  if(dto.weightGrams()!=null&&dto.weightGrams().signum()<0)throw new IllegalArgumentException("El peso no puede ser negativo");
  if(dto.discountPercent()!=null&&(dto.discountPercent()<0||dto.discountPercent()>100))
   throw new IllegalArgumentException("El descuento debe estar entre 0 y 100");
  Product p= dto.id()==null ? new Product() : repository.findByIdForUpdate(dto.id()).orElseThrow(()->new NoSuchElementException("Joya no encontrada"));
  int previousStock=p.getStock()==null?0:p.getStock();
  int requestedStock=dto.stock()==null?0:dto.stock();
  if(dto.id()!=null&&requestedStock<reservedStock(p.getId()))
   throw new IllegalStateException("El nuevo stock no puede quedar bajo las unidades reservadas en pedidos pendientes");
  p.setSku(dto.sku()); p.setSlug(dto.slug()==null||dto.slug().isBlank()?slug(dto.sku()+"-"+dto.title()):dto.slug());
  p.setTitle(dto.title()); p.setCategory(dto.category()); p.setCostPrice(dto.costPrice()); p.setPrice(dto.price());
  p.setDiscountPercent(dto.discountPercent()==null?0:dto.discountPercent()); p.setStock(requestedStock);
  p.setWeightGrams(dto.weightGrams());
  p.setStatus(dto.status()==null||dto.status().isBlank()?(p.getStock()>0?"Activo":"Agotado"):dto.status().trim());
  p.setImageUrl(dto.imageUrl()); p.setDescription(dto.description());
  p.setMaterial("Plata Nacional 925");
  Product saved=repository.save(p);
  int change=requestedStock-previousStock;
  if(change!=0)movements.record(saved,change,previousStock,requestedStock,dto.id()==null?"ALTA":"AJUSTE",
   null,actor,dto.id()==null?"Stock inicial":"Ajuste desde la ficha de producto");
  return adminDto(saved);
 }
 @Transactional
 public ProductAdminDTO adjustStock(Long id,int delta,String reason,String actor){
  if(delta==0)throw new IllegalArgumentException("El ajuste de stock debe ser distinto de cero");
  if(reason==null||reason.isBlank())throw new IllegalArgumentException("Indique el motivo del ajuste");
  Product product=repository.findByIdForUpdate(id).orElseThrow(()->new NoSuchElementException("Joya no encontrada"));
  int before=product.getStock()==null?0:product.getStock();
  int after;
  try{after=Math.addExact(before,delta);}
  catch(ArithmeticException ex){throw new IllegalArgumentException("El ajuste supera el rango de stock permitido",ex);}
  if(after<0)throw new IllegalStateException("El ajuste no puede dejar stock negativo");
  if(after<reservedStock(id))throw new IllegalStateException("El ajuste dejaría menos stock que las unidades reservadas");
  product.setStock(after);
  if(after==0)product.setStatus("Agotado");
  else if("Agotado".equalsIgnoreCase(product.getStatus()))product.setStatus("Activo");
  Product saved=repository.save(product);
  movements.record(saved,delta,before,after,"AJUSTE",null,actor,reason.trim());
  return adminDto(saved);
 }
 @Transactional
 public void adminDelete(Long id,String actor){
  Product product=repository.findByIdForUpdate(id).orElseThrow(()->new NoSuchElementException("Joya no encontrada"));
  if(reservedStock(id)>0)throw new IllegalStateException("No se puede eliminar una joya con stock reservado en pedidos pendientes");
  int stock=product.getStock()==null?0:product.getStock();
  if(stock>0)movements.record(product,-stock,stock,0,"ELIMINACION",null,actor,"Stock retirado al eliminar el producto");
  repository.delete(product);
 }
 @Transactional
 public void adminDelete(Long id){adminDelete(id,"SYSTEM");}
 private int reservedStock(Long productId){
  return Math.toIntExact(orders.reservedQuantity(productId,java.time.LocalDateTime.now()));
 }
 private String slug(String value){return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");}
 private ProductPublicDTO publicDto(Product p){return new ProductPublicDTO(p.getId(),p.getSku(),p.getSlug(),p.getTitle(),p.getCategory(),p.getMaterial(),p.getWeightGrams(),p.getPrice(),p.getDiscountPercent(),p.getStock(),p.getStatus(),p.getImageUrl(),p.getDescription(),p.getSizesAvailable(),p.getAllowEngraving());}
 private ProductAdminDTO adminDto(Product p){
  BigDecimal profit=p.getPrice()==null||p.getCostPrice()==null?BigDecimal.ZERO:p.getPrice().subtract(p.getCostPrice());
  BigDecimal margin=p.getCostPrice()==null||p.getCostPrice().signum()==0?BigDecimal.ZERO:profit.multiply(new BigDecimal("100")).divide(p.getCostPrice(),2,RoundingMode.HALF_UP);
  return new ProductAdminDTO(p.getId(),p.getSku(),p.getSlug(),p.getTitle(),p.getCategory(),p.getCostPrice(),p.getPrice(),profit,margin,p.getDiscountPercent(),p.getStock(),p.getStatus(),p.getImageUrl(),p.getDescription(),p.getWeightGrams());
 }
}
