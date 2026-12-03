package cl.rjoyas;

import cl.rjoyas.service.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;

class GoogleTokenVerifierTest {
 @Test void acceptsVerifiedTokenOnlyForConfiguredAudience(){
  RestClient.Builder builder=RestClient.builder();
  MockRestServiceServer server=MockRestServiceServer.bindTo(builder).build();
  server.expect(requestTo(containsString("id_token=google-id-token")))
   .andRespond(withSuccess("{\"aud\":\"web-client.apps.googleusercontent.com\",\"email\":\"user@example.com\",\"email_verified\":\"true\",\"name\":\"Google User\"}",MediaType.APPLICATION_JSON));
  GoogleTokenVerifier verifier=new GoogleTokenVerifier(builder,"web-client.apps.googleusercontent.com");

  var user=verifier.verify("google-id-token");

  assertEquals("user@example.com",user.email());
  assertEquals("Google User",user.name());
  server.verify();
 }

 @Test void rejectsTokenFromDifferentAudience(){
  RestClient.Builder builder=RestClient.builder();
  MockRestServiceServer server=MockRestServiceServer.bindTo(builder).build();
  server.expect(requestTo(containsString("id_token=google-id-token")))
   .andRespond(withSuccess("{\"aud\":\"other-client.apps.googleusercontent.com\",\"email\":\"user@example.com\",\"email_verified\":\"true\"}",MediaType.APPLICATION_JSON));
  GoogleTokenVerifier verifier=new GoogleTokenVerifier(builder,"web-client.apps.googleusercontent.com");

  assertThrows(IllegalArgumentException.class,()->verifier.verify("google-id-token"));
  server.verify();
 }
}
