package cl.rjoyas.controller;

import cl.rjoyas.service.AuthService;
import cl.rjoyas.service.GoogleTokenVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class AuthController {
 private final AuthService service;
 private final GoogleTokenVerifier googleVerifier;
 @Value("${app.cookie.secure:false}") private boolean secureCookie;
 public AuthController(AuthService service,GoogleTokenVerifier googleVerifier){this.service=service;this.googleVerifier=googleVerifier;}
 record LoginRequest(String email,String password){}
 record RegisterRequest(String name,String email,String password,String phone,String rut){}
 record GoogleRequest(String credential){}

 @PostMapping("/login") public ResponseEntity<Map<String,Object>> login(@RequestBody LoginRequest request){
  return authenticated(service.login(request.email(),request.password()));
 }
 @PostMapping("/register") public ResponseEntity<Map<String,Object>> register(@RequestBody RegisterRequest request){
  return authenticated(service.register(request.name(),request.email(),request.password(),request.phone(),request.rut()));
 }
 @PostMapping("/google") public ResponseEntity<Map<String,Object>> google(@RequestBody GoogleRequest request){
  var identity=googleVerifier.verify(request.credential());
  return authenticated(service.loginWithGoogle(identity.email(),identity.name()));
 }
 @PostMapping("/logout") public ResponseEntity<Void> logout(){
  ResponseCookie cookie=ResponseCookie.from("rjoyas_access","").httpOnly(true).secure(secureCookie)
   .sameSite("Strict").path("/").maxAge(Duration.ZERO).build();
  return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE,cookie.toString()).build();
 }
 @PostMapping("/refresh") public ResponseEntity<Void> refresh(){
  return ResponseEntity.status(501).build();
 }

 private ResponseEntity<Map<String,Object>> authenticated(Map<String,Object> session){
  String token=(String)session.get("accessToken");
  ResponseCookie cookie=ResponseCookie.from("rjoyas_access",token).httpOnly(true).secure(secureCookie)
   .sameSite("Strict").path("/").maxAge(Duration.ofMinutes(15)).build();
  return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie.toString()).body(session);
 }
}
