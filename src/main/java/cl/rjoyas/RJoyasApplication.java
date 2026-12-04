package cl.rjoyas;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication
@EnableScheduling
public class RJoyasApplication {
 public static void main(String[] args) { SpringApplication.run(RJoyasApplication.class, args); }
}
