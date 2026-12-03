package cl.rjoyas.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Service
public class GoogleTokenVerifier {
 private final RestClient restClient;
 private final String clientId;

 public GoogleTokenVerifier(RestClient.Builder builder,@Value("${app.google.client-id:}") String clientId){
  this.restClient=builder.build();
  this.clientId=clientId;
 }

 public VerifiedGoogleUser verify(String credential){
  if(credential==null||credential.isBlank())throw new IllegalArgumentException("Google credential is required");
  if(clientId==null||clientId.isBlank())throw new IllegalStateException("Google OAuth client ID is not configured");
  var uri=UriComponentsBuilder.fromUriString("https://oauth2.googleapis.com/tokeninfo")
   .queryParam("id_token",credential).build().encode().toUri();
  final Map<?,?> claims;
  try{
   claims=restClient.get().uri(uri).retrieve().body(Map.class);
  }catch(RestClientException ex){
   throw new IllegalArgumentException("Google credential could not be verified");
  }
  if(claims==null||!clientId.equals(claims.get("aud")))throw new IllegalArgumentException("Google token audience is invalid");
  if(!"true".equalsIgnoreCase(String.valueOf(claims.get("email_verified"))))throw new IllegalArgumentException("Google email is not verified");
  Object email=claims.get("email"),name=claims.get("name");
  if(!(email instanceof String)||((String)email).isBlank())throw new IllegalArgumentException("Google token has no email");
  return new VerifiedGoogleUser((String)email,name instanceof String?(String)name:(String)email);
 }

 public record VerifiedGoogleUser(String email,String name){}
}
