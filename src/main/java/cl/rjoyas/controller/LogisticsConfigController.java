package cl.rjoyas.controller;

import cl.rjoyas.service.LogisticsConfigService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class LogisticsConfigController {
 private final LogisticsConfigService logistics;
 public LogisticsConfigController(LogisticsConfigService logistics){this.logistics=logistics;}
 @GetMapping("/logistics/config")
 public LogisticsConfigService.PublicConfigView publicConfig(){return logistics.publicConfig();}
 @GetMapping("/admin/logistics")
 public LogisticsConfigService.AdminConfigView adminConfig(){return logistics.adminConfig();}
 @PutMapping("/admin/logistics/config")
 public LogisticsConfigService.AdminConfigView updateConfig(@RequestBody LogisticsConfigService.ConfigUpdateRequest request){
  return logistics.updateConfig(request);
 }
 @PutMapping("/admin/logistics/rates/{id}")
 public LogisticsConfigService.RateView updateRate(@PathVariable Long id,@RequestBody LogisticsConfigService.RateUpdateRequest request){
  return logistics.updateRate(id,request);
 }
}
