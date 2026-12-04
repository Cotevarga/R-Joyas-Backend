package cl.rjoyas;

import cl.rjoyas.service.AuthService;
import cl.rjoyas.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndRecommendationsTest {
 @Autowired AuthService authService;
 @Autowired UserRepository users;
 @Autowired MockMvc mvc;

 @Test @Transactional void loginRestoresConfiguredAdminRoleAndRecommendationsAreAvailable() throws Exception {
  var maria=users.findByEmail("mariajosevarga@gmail.com").orElseThrow();
  maria.setRole("customer");
  users.save(maria);
  Map<String,Object> login=authService.login("mariajosevarga@gmail.com","test-maria-password");
  assertNotNull(login.get("accessToken"));
  assertEquals("admin",((Map<?,?>)login.get("user")).get("role"));
  mvc.perform(get("/api/v1/admin/products").header("Authorization","Bearer "+login.get("accessToken")))
   .andExpect(status().isOk());

  mvc.perform(get("/api/v1/products/recommendations"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)));
 }
}
