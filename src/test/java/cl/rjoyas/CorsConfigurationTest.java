package cl.rjoyas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "FRONTEND_URL=https://r-joyas-frontend.vercel.app,https://*.vercel.app")
@AutoConfigureMockMvc
class CorsConfigurationTest {
 @Autowired
 private MockMvc mockMvc;

 @Test
 void allowsConfiguredProductionAndPreviewOriginsOnUnauthenticatedPreflight() throws Exception {
  assertPreflightAllowed("https://r-joyas-frontend.vercel.app");
  assertPreflightAllowed("https://preview-pr-123.vercel.app");
 }

 @Test
 void permitsLocalDevelopmentOrigin() throws Exception {
  assertPreflightAllowed("http://localhost:5173");
 }

 @Test
 void rejectsOriginsOutsideConfiguredAllowlist() throws Exception {
  mockMvc.perform(options("/api/v1/products")
    .header("Origin", "https://untrusted.example")
    .header("Access-Control-Request-Method", "GET"))
   .andExpect(status().isForbidden());
 }

 private void assertPreflightAllowed(String origin) throws Exception {
  mockMvc.perform(options("/api/v1/admin/products")
    .header("Origin", origin)
    .header("Access-Control-Request-Method", "GET")
    .header("Access-Control-Request-Headers", "authorization,content-type"))
   .andExpect(status().isOk())
   .andExpect(header().string("Access-Control-Allow-Origin", origin))
   .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
   .andExpect(header().string("Access-Control-Allow-Methods", containsString("GET")))
   .andExpect(header().string("Access-Control-Allow-Methods", containsString("OPTIONS")));
 }
}
