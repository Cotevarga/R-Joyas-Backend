package cl.rjoyas.controller;

import cl.rjoyas.service.PromoModalService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PromoModalController {
 private final PromoModalService promo;

 public PromoModalController(PromoModalService promo) { this.promo = promo; }

 @GetMapping("/promo-modal")
 public PromoModalService.PromoView publicPromo() { return promo.publicPromo(); }

 @GetMapping("/admin/promo-modal")
 public PromoModalService.PromoView adminPromo() { return promo.adminPromo(); }

 @PutMapping("/admin/promo-modal")
 public PromoModalService.PromoView update(@RequestBody PromoModalService.PromoRequest request) {
  return promo.update(request);
 }
}
