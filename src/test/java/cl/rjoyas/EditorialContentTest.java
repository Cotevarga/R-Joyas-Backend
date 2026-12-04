package cl.rjoyas;

import cl.rjoyas.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EditorialContentTest {
 @Autowired MockMvc mvc;
 @Autowired AuthService auth;

 @Test void publicEditorialEndpointsServeSeededAboutAndBlogContent() throws Exception {
  mvc.perform(get("/api/v1/content/about"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.historyTitle").isNotEmpty())
   .andExpect(jsonPath("$.qualityParagraphOne", containsString("92,5%")));

  mvc.perform(get("/api/v1/blog"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(4))
   .andExpect(content().string(containsString("mitos-limpieza-plata")));

  mvc.perform(get("/api/v1/blog/mitos-limpieza-plata"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.content", containsString("pasta de dientes")));
 }

 @Test void onlyAdminsCanEditAboutAndManageBlogPosts() throws Exception {
  mvc.perform(put("/api/v1/admin/content/about").contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isForbidden());
  Map<String,Object> admin = auth.login("mariajosevarga@gmail.com", "test-maria-password");
  String token = (String) admin.get("accessToken");

  mvc.perform(put("/api/v1/admin/content/about")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"heroTitle":"Nuestra historia","heroIntro":"Introducción editorial","historyTitle":"Plata chilena",
      "historyParagraphOne":"Tradición de orfebrería","historyParagraphTwo":"Ley 925 nacional",
      "qualityTitle":"Calidad 925","qualityParagraphOne":"92,5% plata pura","qualityParagraphTwo":"Uso responsable",
      "passionTitle":"El mejor regalo","passionParagraphOne":"Rodrigo González y su equipo",
      "passionParagraphTwo":"Atención cercana","quote":"Elegir con sentido"}
     """))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.heroTitle").value("Nuestra historia"));

  mvc.perform(get("/api/v1/content/about"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.heroTitle").value("Nuestra historia"));

  String postBody = """
   {"title":"Guía de prueba","category":"Cuidado","excerpt":"Resumen de prueba",
    "content":"## Pasos\\nContenido completo","imageUrl":null,"published":true}
   """;
  var created = mvc.perform(post("/api/v1/admin/blog")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON).content(postBody))
   .andExpect(status().isCreated())
   .andExpect(jsonPath("$.slug").value("guia-de-prueba"))
   .andReturn();
  String createdJson = created.getResponse().getContentAsString();
  long postId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(createdJson).get("id").asLong();

  mvc.perform(get("/api/v1/blog/guia-de-prueba"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.content", containsString("Contenido completo")));

  mvc.perform(put("/api/v1/admin/blog/" + postId)
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"title":"Guía actualizada","category":"Cuidado","excerpt":"Resumen actualizado",
      "content":"Contenido actualizado","published":false}
     """))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.slug").value("guia-actualizada"));

  mvc.perform(delete("/api/v1/admin/blog/" + postId).header("Authorization", "Bearer " + token))
   .andExpect(status().isNoContent());
 }

 @Test void campaignsArePublicToReadAndAdminOnlyToManage() throws Exception {
  mvc.perform(get("/api/v1/hero-slides"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$[0].title").isNotEmpty());
  mvc.perform(get("/api/v1/promo-modal"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$[0].active").value(true));
  mvc.perform(get("/api/v1/admin/hero-slides")).andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/admin/promo-modal").contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isForbidden());
  mvc.perform(put("/api/v1/admin/promo-modal").contentType(MediaType.APPLICATION_JSON).content("{}"))
   .andExpect(status().isForbidden());

  Map<String,Object> admin = auth.login("mariajosevarga@gmail.com", "test-maria-password");
  String token = (String) admin.get("accessToken");
  var created = mvc.perform(post("/api/v1/admin/hero-slides")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"title":"Colección de otoño","subtitle":"Piezas de plata 925","imageUrl":"https://videos.example/hero.mp4","mediaType":"VIDEO",
      "buttonText":"Ver joyas","targetUrl":"/catalogo","sortOrder":1,"active":true}
     """))
   .andExpect(status().isCreated())
   .andExpect(jsonPath("$.title").value("Colección de otoño"))
   .andExpect(jsonPath("$.mediaType").value("VIDEO"))
   .andReturn();
  long id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(created.getResponse().getContentAsString()).get("id").asLong();

  var imageOnlySlide = mvc.perform(post("/api/v1/admin/hero-slides")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"title":"","subtitle":null,"imageUrl":"https://images.example/hero-clean.jpg",
      "buttonText":"","buttonUrl":null,"targetUrl":null,"sortOrder":2,"active":true}
     """))
   .andExpect(status().isCreated())
   .andExpect(jsonPath("$.title").value(""))
   .andExpect(jsonPath("$.buttonText").value(""))
   .andExpect(jsonPath("$.buttonUrl").value(""))
   .andExpect(jsonPath("$.imageUrl").value("https://images.example/hero-clean.jpg"))
   .andReturn();
  long imageOnlySlideId = new com.fasterxml.jackson.databind.ObjectMapper()
   .readTree(imageOnlySlide.getResponse().getContentAsString()).get("id").asLong();

  var createdPromo = mvc.perform(post("/api/v1/admin/promo-modal")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"active":true,"title":"","subtitle":null,"description":"","imageUrl":"https://images.example/promo.jpg",
      "buttonText":"","buttonUrl":"/catalogo","targetUrl":null}
     """))
   .andExpect(status().isCreated())
   .andExpect(jsonPath("$.active").value(true))
   .andExpect(jsonPath("$.title").value(""))
   .andExpect(jsonPath("$.buttonText").value(""))
   .andExpect(jsonPath("$.buttonUrl").value("/catalogo"))
   .andReturn();
  long promoId = new com.fasterxml.jackson.databind.ObjectMapper()
   .readTree(createdPromo.getResponse().getContentAsString()).get("id").asLong();

  var secondPromo = mvc.perform(post("/api/v1/admin/promo-modal")
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"active":false,"imageUrl":"https://videos.example/promo-second.mp4","mediaType":"VIDEO"}
     """))
   .andExpect(status().isCreated())
   .andExpect(jsonPath("$.mediaType").value("VIDEO"))
   .andReturn();
  long secondPromoId = new com.fasterxml.jackson.databind.ObjectMapper()
   .readTree(secondPromo.getResponse().getContentAsString()).get("id").asLong();
  assertNotEquals(promoId, secondPromoId);

  mvc.perform(get("/api/v1/promo-modal"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(2));
  mvc.perform(put("/api/v1/admin/promo-modal/" + promoId)
    .header("Authorization", "Bearer " + token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("""
     {"active":false,"title":null,"subtitle":"","description":null,
      "imageUrl":"https://images.example/promo.jpg","buttonText":null,"buttonUrl":null}
     """))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.active").value(false));
  mvc.perform(get("/api/v1/promo-modal"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(1));
  mvc.perform(delete("/api/v1/admin/promo-modal/" + promoId).header("Authorization", "Bearer " + token))
   .andExpect(status().isNoContent());
  mvc.perform(delete("/api/v1/admin/promo-modal/" + secondPromoId).header("Authorization", "Bearer " + token))
   .andExpect(status().isNoContent());
  mvc.perform(delete("/api/v1/admin/hero-slides/" + id).header("Authorization", "Bearer " + token))
   .andExpect(status().isNoContent());
  mvc.perform(delete("/api/v1/admin/hero-slides/" + imageOnlySlideId).header("Authorization", "Bearer " + token))
   .andExpect(status().isNoContent());
 }

 @Test void paymentMethodsEndpointIsPublicAndDoesNotAdvertiseUnconfiguredProviders() throws Exception {
  mvc.perform(get("/api/v1/payments/methods"))
   .andExpect(status().isOk())
   .andExpect(jsonPath("$.methods.length()").value(5))
   .andExpect(jsonPath("$.methods[?(@.id == 'FLOW')].enabled").value(true))
   .andExpect(jsonPath("$.methods[?(@.id == 'WEBPAY')].enabled").value(false))
   .andExpect(jsonPath("$.methods[?(@.id == 'MERCADOPAGO')].enabled").value(false))
   .andExpect(jsonPath("$.methods[?(@.id == 'WHATSAPP')].enabled").value(false));
 }
}
