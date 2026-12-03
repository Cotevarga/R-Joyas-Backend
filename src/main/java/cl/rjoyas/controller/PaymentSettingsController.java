package cl.rjoyas.controller;

import cl.rjoyas.service.PaymentSettingsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/payment-settings")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class PaymentSettingsController {
 private final PaymentSettingsService settings;
 public PaymentSettingsController(PaymentSettingsService settings){this.settings=settings;}
 @GetMapping public PaymentSettingsService.SettingsView get(){return settings.getSettings();}
 @PutMapping public PaymentSettingsService.SettingsView update(@RequestBody PaymentSettingsService.SettingsRequest request){return settings.saveSettings(request);}
}
