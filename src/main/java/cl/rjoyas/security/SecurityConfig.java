package cl.rjoyas.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
 private final JwtFilter jwtFilter;
 public SecurityConfig(JwtFilter jwtFilter){this.jwtFilter=jwtFilter;}

 @Bean
 CorsConfigurationSource corsConfigurationSource(@Value("${FRONTEND_URL:}") String frontendUrls) {
  CorsConfiguration configuration = new CorsConfiguration();
  List<String> originPatterns = Stream.concat(
   Stream.of("http://localhost:5173", "http://127.0.0.1:5173"),
   Arrays.stream(frontendUrls.split(",")).map(String::trim).filter(origin -> !origin.isEmpty())
  ).distinct().toList();
  configuration.setAllowedOriginPatterns(originPatterns);
  configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
  configuration.setAllowedHeaders(List.of("*"));
  configuration.setAllowCredentials(true);
  configuration.setMaxAge(3600L);

  UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
  source.registerCorsConfiguration("/**", configuration);
  return source;
 }

 @Bean
 SecurityFilterChain filter(HttpSecurity http) throws Exception {
  http.csrf(c -> c.disable())
   .cors(c -> {})
   .authorizeHttpRequests(a -> a
    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
    .requestMatchers("/api/v1/auth/**", "/api/v1/payments/**", "/api/v1/logistics/**",
     "/api/v1/contact-messages", "/swagger-ui/**", "/api-docs/**", "/h2-console/**").permitAll()
    .requestMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/blog/**", "/api/v1/content/**",
     "/api/v1/hero-slides/**", "/api/v1/promo-modal",
     "/uploads/**", "/api/v1/orders/*/invoice").permitAll()
    .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
    .anyRequest().authenticated())
   .headers(h -> h.frameOptions(f -> f.disable()));
  http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }

 @Bean
 PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
