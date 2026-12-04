package cl.rjoyas.service;

import cl.rjoyas.entity.User;
import cl.rjoyas.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class AuthService {
 private final UserRepository users;
 private final PasswordEncoder encoder;
 @Value("${app.jwt.secret}") private String secret;
 @Value("${app.jwt.access-minutes:15}") private long accessMinutes;
 @Value("${app.admins.maria.email:mariajosevarga@gmail.com}") private String mariaAdminEmail;
 @Value("${app.admins.rodrigo.email:rodalegon@gmail.com}") private String rodrigoAdminEmail;

 public AuthService(UserRepository users,PasswordEncoder encoder){this.users=users;this.encoder=encoder;}

 @Transactional
 public Map<String,Object> register(String name,String email,String password,String phone,String rut){
  String normalizedEmail=normalizeEmail(email);
  if(users.findByEmail(normalizedEmail).isPresent())throw new IllegalArgumentException("El correo ya está registrado");
  User user=new User();user.setName(name);user.setEmail(normalizedEmail);user.setPasswordHash(encoder.encode(password));
  user.setPhone(phone);user.setRut(rut);users.save(user);
  return session(user);
 }

 public Map<String,Object> login(String email,String password){
  User user=users.findByEmail(normalizeEmail(email)).orElseThrow(()->new NoSuchElementException("Credenciales inválidas"));
  if(!user.isEnabled())throw new NoSuchElementException("La cuenta está desactivada");
  if(user.getPasswordHash()==null||!encoder.matches(password,user.getPasswordHash()))throw new NoSuchElementException("Credenciales inválidas");
  if(isOfficialAdmin(user.getEmail())&&!"admin".equalsIgnoreCase(user.getRole())){
   user.setRole("admin");
   user=users.save(user);
  }
  return session(user);
 }

 @Transactional
 public Map<String,Object> loginWithGoogle(String email,String name){
  String normalizedEmail=normalizeEmail(email);
  User user=users.findByEmail(normalizedEmail).orElseGet(User::new);
  if(user.getId()!=null&&!user.isEnabled())throw new NoSuchElementException("La cuenta está desactivada");
  if(user.getId()==null){user.setEmail(normalizedEmail);user.setRole("customer");}
  user.setName(name);
  user.setAuthProvider("google");
  if(isOfficialAdmin(normalizedEmail))user.setRole("admin");
  return session(users.save(user));
 }

 private Map<String,Object> session(User user){
  String token=Jwts.builder().subject(user.getEmail()).claim("role",user.getRole()).claim("name",user.getName())
   .expiration(new Date(System.currentTimeMillis()+accessMinutes*60_000))
   .signWith(Keys.hmacShaKeyFor(secret.getBytes())).compact();
  return Map.of("accessToken",token,"user",Map.of("id",user.getId(),"name",user.getName(),"email",user.getEmail(),"role",user.getRole()));
 }

 private boolean isOfficialAdmin(String email){
  return email.equalsIgnoreCase(mariaAdminEmail)||email.equalsIgnoreCase(rodrigoAdminEmail);
 }

 private String normalizeEmail(String email){
  if(email==null||email.isBlank())throw new IllegalArgumentException("El correo es obligatorio");
  return email.trim().toLowerCase(Locale.ROOT);
 }
}
