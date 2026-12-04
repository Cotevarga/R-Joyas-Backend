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
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
@Configuration
public class DataInitializer {
 @Value("${app.docs.dir}") private String docsDir;
 @Bean CommandLineRunner importCatalog(ProductRepository repository,StockMovementService stockMovements){
  return args -> {
   if(repository.count()>0)return;
   Path xls=Path.of(docsDir,"Catálogo_2026.xlsx");
   if(!Files.exists(xls)){return;}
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
  };
 }
 private static String text(Row r,int i){Cell c=r.getCell(i); return c==null?"":c.toString().trim();}
 private static double number(Row r,int i){Cell c=r.getCell(i);return c==null?0:c.getCellType()==CellType.NUMERIC?c.getNumericCellValue():Double.parseDouble(c.toString().replace(",","").trim());}
 private static BigDecimal decimal(Row r,int i){double v=number(r,i);return BigDecimal.valueOf(v);}
 private static String slug(String s){String n=Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+","").toLowerCase();return n.replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");}
}
