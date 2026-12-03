package cl.rjoyas.config;

import cl.rjoyas.entity.User;
import cl.rjoyas.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Configuration
public class SeedConfig {
 private static final Logger log=LoggerFactory.getLogger(SeedConfig.class);

 @Bean CommandLineRunner seedOfficialAdmins(
   UserRepository users,PasswordEncoder encoder,
   @Value("${app.admins.maria.email:mariajosevarga@gmail.com}") String mariaEmail,
   @Value("${app.admins.maria.name:María José Vargas}") String mariaName,
   @Value("${app.admins.maria.password:}") String mariaPassword,
   @Value("${app.admins.rodrigo.email:rodalegon@gmail.com}") String rodrigoEmail,
   @Value("${app.admins.rodrigo.name:Rodrigo González}") String rodrigoName,
   @Value("${app.admins.rodrigo.password:}") String rodrigoPassword){
  return args->{
   demoteLegacyDemoAdmin(users);
   seedAdmin(users,encoder,mariaEmail,mariaName,mariaPassword);
   seedAdmin(users,encoder,rodrigoEmail,rodrigoName,rodrigoPassword);
  };
 }

 private void seedAdmin(UserRepository users,PasswordEncoder encoder,String email,String name,String password){
  if(password==null||password.isBlank()){
   log.warn("Skipping admin bootstrap for {}: configure its local ADMIN_*_PASSWORD variable.",email);
   return;
  }
  User user=users.findByEmail(email.toLowerCase()).orElseGet(User::new);
  if(user.getId()==null){user.setEmail(email.toLowerCase());user.setAuthProvider("local");}
  user.setName(name);user.setRole("admin");
  if(user.getPasswordHash()==null||!encoder.matches(password,user.getPasswordHash()))user.setPasswordHash(encoder.encode(password));
  users.save(user);
 }

 private void demoteLegacyDemoAdmin(UserRepository users){
  Optional<User> legacy=users.findByEmail("admin@rjoyas.cl");
  if(legacy.isPresent()&&"admin".equalsIgnoreCase(legacy.get().getRole())){
   User user=legacy.get();user.setRole("customer");user.setPasswordHash(null);users.save(user);
   log.warn("Disabled the legacy demo administrator account.");
  }
 }
}
