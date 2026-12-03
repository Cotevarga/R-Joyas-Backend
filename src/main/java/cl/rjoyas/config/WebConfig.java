package cl.rjoyas.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
import java.nio.file.Path;
@Configuration
public class WebConfig implements WebMvcConfigurer {
 @Value("${app.fotos.dir}") private String fotosDir;
 @Override public void addResourceHandlers(ResourceHandlerRegistry registry){
  String location=Path.of(fotosDir).toAbsolutePath().normalize().toUri().toString();
  if(!location.endsWith("/"))location+="/";
  registry.addResourceHandler("/uploads/fotos/**").addResourceLocations(location);
 }
}
