package cl.rjoyas;

import cl.rjoyas.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductSecurityAndCatalogTest {
 @Autowired MockMvc mvc;
 @Autowired AuthService authService;

 @Test void importsAllCatalogProductsAndKeepsCostsOutOfPublicDto() throws Exception {
  mvc.perform(get("/api/v1/products").accept(MediaType.APPLICATION_JSON))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(67))
   .andExpect(content().string(not(containsString("costPrice"))))
   .andExpect(content().string(not(containsString("profitMarginPercent"))));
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
