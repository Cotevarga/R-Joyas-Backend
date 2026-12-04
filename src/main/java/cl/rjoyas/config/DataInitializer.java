package cl.rjoyas.config;
import cl.rjoyas.entity.Product;
import cl.rjoyas.repository.ProductRepository;
import cl.rjoyas.service.StockMovementService;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.io.FileInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
@Configuration
public class DataInitializer {
 @Value("${app.docs.dir}") private String docsDir;
 @Bean CommandLineRunner importCatalog(ProductRepository repository,StockMovementService stockMovements){
  return args -> {
   if(repository.count()==0)importLegacyCatalog(repository,stockMovements);
   importMissingMasterProducts(repository,stockMovements);
  };
 }
 private void importLegacyCatalog(ProductRepository repository,StockMovementService stockMovements)throws Exception{
  Path xls=Path.of(docsDir,"Catálogo_2026.xlsx");
  if(!Files.exists(xls))return;
  try(FileInputStream in=new FileInputStream(xls.toFile()); Workbook wb=WorkbookFactory.create(in)){
   Sheet sheet=wb.getSheetAt(0);
   for(int r=1;r<=sheet.getLastRowNum();r++){
    Row row=sheet.getRow(r); if(row==null)continue;
    String sku=text(row,0); if(sku.isBlank())continue;
    String category=text(row,1),title=text(row,2);
    int stock=(int)number(row,5);
    BigDecimal weight=decimal(row,6),cost=decimal(row,7),price=decimal(row,8);
    String image=text(row,10),description=text(row,11);
    if(image.isBlank())image=sku+".jpg";
    Product p=new Product(); p.setSku(sku); p.setCategory(category); p.setTitle(title); p.setStock(stock);
    p.setWeightGrams(weight); p.setCostPrice(cost); p.setPrice(price); p.setDescription(description);
    p.setImageUrl("/uploads/fotos/"+image); p.setMaterial("Plata Nacional 925"); p.setStatus(stock>0?"Activo":"Agotado");
    p.setDiscountPercent(0); p.setAllowEngraving(category.equals("Aros")||category.equals("Collar"));
    p.setSlug(slug(sku+"-"+title)); p.setSizesAvailable(category.equals("Aros")?"[]":"[\"12\",\"14\",\"16\",\"18\",\"20\"]");
    Product saved=repository.save(p);
    if(stock>0)stockMovements.record(saved,stock,0,stock,"IMPORTACION",null,"SYSTEM",
     "Stock inicial importado desde Catálogo_2026.xlsx");
   }
  }
 }
 private void importMissingMasterProducts(ProductRepository repository,StockMovementService stockMovements)throws Exception{
  Path masterFile=Path.of(docsDir,"Maestro_Productos.xlsx");
  if(!Files.exists(masterFile))return;
  try(FileInputStream in=new FileInputStream(masterFile.toFile()); Workbook wb=WorkbookFactory.create(in)){
   Sheet sheet=wb.getSheetAt(0);
   Set<String> missingTitles=new HashSet<>();
   for(int r=1;r<=sheet.getLastRowNum();r++){
    Row row=sheet.getRow(r);
    if(row==null)continue;
    String sku=text(row,0),title=text(row,2);
    if(!sku.isBlank()&&repository.findBySku(sku).isEmpty())missingTitles.add(productKey(title));
   }
   if(missingTitles.isEmpty())return;
   Map<String,ProductSource> sourceData=readJoyasData(missingTitles);
   for(int r=1;r<=sheet.getLastRowNum();r++){
    Row row=sheet.getRow(r); if(row==null)continue;
    String sku=text(row,0),title=text(row,2);
    if(sku.isBlank()||repository.findBySku(sku).isPresent())continue;
    String category=text(row,1),image=text(row,3),description=text(row,4);
    if(image.isBlank())image=sku+".jpg";
    ProductSource data=sourceData.get(productKey(title));
    if(data==null||data.count==0)throw new IllegalStateException("No se encontraron costo, peso y precio para "+sku+" ("+title+") en Joyas.xlsx");
    int stock=data.availableStock;
    Product product=new Product();
    product.setSku(sku); product.setSlug(slug(sku+"-"+title)); product.setTitle(title); product.setCategory(category);
    product.setMaterial("Plata Nacional 925"); product.setWeightGrams(data.averageWeight());
    product.setCostPrice(data.averageCost()); product.setPrice(data.price); product.setDiscountPercent(0);
    product.setStock(stock); product.setStatus(stock>0?"Activo":"Agotado");
    product.setImageUrl("/uploads/fotos/"+image); product.setDescription(description);
    product.setAllowEngraving(category.equals("Aros")||category.equals("Collar")); product.setSizesAvailable("[]");
    Product saved=repository.save(product);
    if(stock>0)stockMovements.record(saved,stock,0,stock,"IMPORTACION",null,"SYSTEM",
     "Stock inicial importado desde Joyas.xlsx");
   }
  }
 }
 private Map<String,ProductSource> readJoyasData(Set<String> productTitles)throws Exception{
  Path xls=Path.of(docsDir,"Joyas.xlsx");
  if(!Files.exists(xls))throw new java.io.FileNotFoundException("No se encontró Joyas.xlsx en "+docsDir);
  try(FileInputStream in=new FileInputStream(xls.toFile()); Workbook wb=WorkbookFactory.create(in)){
   Sheet sheet=wb.getSheetAt(0);
   Map<String,Integer> columns=findJoyasColumns(sheet);
   Map<String,ProductSource> products=new HashMap<>();
   for(int r=0;r<=sheet.getLastRowNum();r++){
    Row row=sheet.getRow(r); if(row==null)continue;
    String title=text(row,columns.get("tipo"));
    String key=productKey(title);
    if(!productTitles.contains(key))continue;
    BigDecimal weight=numeric(row,columns.get("peso neto"));
    BigDecimal cost=numeric(row,columns.get("neto total"));
    BigDecimal price=numeric(row,columns.get("precio venta"));
    if(weight==null||cost==null||price==null)
     throw new IllegalStateException("Faltan peso, costo o precio de venta para "+title+" en Joyas.xlsx, fila "+(r+1));
    String status=productKey(text(row,columns.get("estado")));
    if(!status.equals("disponible")&&!status.equals("vendida"))
     throw new IllegalStateException("Estado no reconocido para "+title+" en Joyas.xlsx, fila "+(r+1)+": "+status);
    ProductSource data=products.computeIfAbsent(key,ignored->new ProductSource());
    data.add(weight,cost,price,status.equals("disponible"));
   }
   return products;
  }
 }
 private static Map<String,Integer> findJoyasColumns(Sheet sheet){
  for(int r=0;r<=sheet.getLastRowNum();r++){
   Row row=sheet.getRow(r); if(row==null)continue;
   Map<String,Integer> columns=new HashMap<>();
   for(Cell cell:row){
    String key=headerKey(cell.toString());
    if(Set.of("tipo","peso neto","neto total","precio venta","estado").contains(key))columns.put(key,cell.getColumnIndex());
   }
   if(columns.keySet().containsAll(Set.of("tipo","peso neto","neto total","precio venta","estado")))return columns;
  }
  throw new IllegalStateException("No se encontró la tabla de productos en Joyas.xlsx");
 }
 private static BigDecimal numeric(Row row,int index){
  Cell cell=row.getCell(index); if(cell==null)return null;
  CellType type=cell.getCellType();
  if(type==CellType.FORMULA)type=cell.getCachedFormulaResultType();
  if(type==CellType.NUMERIC)return BigDecimal.valueOf(cell.getNumericCellValue());
  if(type==CellType.STRING){
   String value=cell.getStringCellValue().trim();
   if(value.isEmpty())return null;
   try{return new BigDecimal(value.replace(',','.'));}catch(NumberFormatException ignored){return null;}
  }
  return null;
 }
 private static String headerKey(String value){
  return Normalizer.normalize(value,Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+","")
   .trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
 }
 private static String productKey(String value){return headerKey(value);}
 private static final class ProductSource{
  private BigDecimal weight=BigDecimal.ZERO,cost=BigDecimal.ZERO,price;
  private int count,availableStock;
  private void add(BigDecimal itemWeight,BigDecimal itemCost,BigDecimal itemPrice,boolean available){
   if(price!=null&&price.compareTo(itemPrice)!=0)
    throw new IllegalStateException("Precio de venta inconsistente para el mismo producto en Joyas.xlsx");
   weight=weight.add(itemWeight); cost=cost.add(itemCost); price=itemPrice; count++;
   if(available)availableStock++;
  }
  private BigDecimal averageWeight(){return weight.divide(BigDecimal.valueOf(count),2,RoundingMode.HALF_UP);}
  private BigDecimal averageCost(){return cost.divide(BigDecimal.valueOf(count),2,RoundingMode.HALF_UP);}
 }
 private static String text(Row r,int i){Cell c=r.getCell(i); return c==null?"":c.toString().trim();}
 private static double number(Row r,int i){Cell c=r.getCell(i);return c==null?0:c.getCellType()==CellType.NUMERIC?c.getNumericCellValue():Double.parseDouble(c.toString().replace(",","").trim());}
 private static BigDecimal decimal(Row r,int i){double v=number(r,i);return BigDecimal.valueOf(v);}
 private static String slug(String s){String n=Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+","").toLowerCase();return n.replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");}
}
