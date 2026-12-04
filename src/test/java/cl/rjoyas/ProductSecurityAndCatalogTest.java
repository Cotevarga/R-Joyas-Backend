package cl.rjoyas;

import cl.rjoyas.service.AuthService;
import cl.rjoyas.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductSecurityAndCatalogTest {
 @Autowired MockMvc mvc;
 @Autowired AuthService authService;
 @Autowired ProductRepository products;

 @Test void importsAllCatalogProductsAndKeepsCostsOutOfPublicDto() throws Exception {
  mvc.perform(get("/api/v1/products").accept(MediaType.APPLICATION_JSON))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(78))
   .andExpect(content().string(not(containsString("costPrice"))))
   .andExpect(content().string(not(containsString("profitMarginPercent"))));
 }

 @Test void importsMasterProductsWithTheirPricesAndAvailableStock() {
  assertEquals(78,products.count());
  for(String sku: new String[]{"A016","A017","A018","A019","C011","C012","C013","P027","P028","P029","P030"}){
   var product=products.findBySku(sku).orElse(null);
   assertNotNull(product,sku+" should be imported");
   assertTrue(product.getCostPrice().signum()>0,sku+" should have a source cost");
   assertTrue(product.getPrice().signum()>0,sku+" should have a source sale price");
   assertTrue(product.getStock()>0,sku+" should include available units");
   assertEquals("Activo",product.getStatus(),sku);
   assertEquals("/uploads/fotos/"+sku+".jpg",product.getImageUrl(),sku);
  }
  var earrings=products.findBySku("A016").orElse(null);
  assertNotNull(earrings);
  assertEquals(2.89,earrings.getWeightGrams().doubleValue(),0.001);
  assertEquals(4000.50,earrings.getCostPrice().doubleValue(),0.001);
  assertEquals(17900,earrings.getPrice().intValue());
  assertEquals(2,earrings.getStock());
  assertEquals("Activo",earrings.getStatus());

  var bracelet=products.findBySku("P030").orElse(null);
  assertNotNull(bracelet);
  assertEquals(2.990,bracelet.getWeightGrams().doubleValue(),0.001);
  assertEquals(1924.60,bracelet.getCostPrice().doubleValue(),0.001);
  assertEquals(12900,bracelet.getPrice().intValue());
  assertEquals(2,bracelet.getStock());
 }

 @Test void onlyAdminCanReadProductCostsAndMargins() throws Exception {
  mvc.perform(get("/api/v1/admin/products"))
   .andExpect(status().is4xxClientError());

  Map<String,Object> customer=authService.register("Test Customer","customer@rjoyas.test","TestCustomer987!",null,null);
  mvc.perform(get("/api/v1/admin/products").header("Authorization","Bearer "+customer.get("accessToken")))
   .andExpect(status().isForbidden());

  Map<String,Object> admin=authService.login("mariajosevarga@gmail.com","test-maria-password");
  mvc.perform(get("/api/v1/admin/products").header("Authorization","Bearer "+admin.get("accessToken")))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$[0].costPrice").exists())
   .andExpect(jsonPath("$[0].profitMarginPercent").exists());
 }
}
