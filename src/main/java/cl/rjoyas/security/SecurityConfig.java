package cl.rjoyas.security;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
 private final JwtFilter jwtFilter;
 public SecurityConfig(JwtFilter jwtFilter){this.jwtFilter=jwtFilter;}
 @Bean SecurityFilterChain filter(HttpSecurity http)throws Exception{
  http.csrf(c->c.disable()).cors(c->{}).authorizeHttpRequests(a->a
   .requestMatchers("/api/v1/auth/**","/api/v1/products/**","/api/v1/blog/**","/api/v1/content/**","/api/v1/payments/flow/**","/api/v1/logistics/**","/api/v1/contact-messages","/uploads/**","/swagger-ui/**","/api-docs/**","/h2-console/**").permitAll()
   .requestMatchers(HttpMethod.GET,"/api/v1/orders/*/invoice").permitAll()
   .requestMatchers("/api/v1/admin/**").hasRole("ADMIN").anyRequest().authenticated())
   .headers(h->h.frameOptions(f->f.disable()));
  http.addFilterBefore(jwtFilter,UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
}
