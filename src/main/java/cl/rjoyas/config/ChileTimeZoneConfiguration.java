package cl.rjoyas.config;

import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class ChileTimeZoneConfiguration {
 static {
  TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of("America/Santiago")));
 }
}
