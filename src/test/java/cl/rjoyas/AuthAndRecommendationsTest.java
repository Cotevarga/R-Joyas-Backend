package cl.rjoyas;

import cl.rjoyas.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndRecommendationsTest {
 @Autowired AuthService authService;
 @Autowired MockMvc mvc;

 @Test void loginReturnsUsableJwtAndRecommendationsAreAvailable() throws Exception {
  Map<String,Object> login=authService.login("mariajosevarga@gmail.com","test-maria-password");
  assertNotNull(login.get("accessToken"));
  mvc.perform(get("/api/v1/admin/products").header("Authorization","Bearer "+login.get("accessToken")))
   .andExpect(status().isOk());

  mvc.perform(get("/api/v1/products/recommendations"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
 }
}
