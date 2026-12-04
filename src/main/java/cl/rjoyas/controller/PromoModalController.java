package cl.rjoyas.controller;

import cl.rjoyas.service.PromoModalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PromoModalController {
 private final PromoModalService promo;

 public PromoModalController(PromoModalService promo) { this.promo = promo; }

 @GetMapping("/promo-modal")
 public List<PromoModalService.PromoView> publicPromos() { return promo.publicPromos(); }

 @GetMapping("/admin/promo-modal")
 public List<PromoModalService.PromoView> adminPromos() { return promo.adminPromos(); }

 @PostMapping("/admin/promo-modal")
 public ResponseEntity<PromoModalService.PromoView> create(@RequestBody PromoModalService.PromoRequest request) {
  return ResponseEntity.status(HttpStatus.CREATED).body(promo.create(request));
 }

 @PutMapping("/admin/promo-modal/{id}")
 public PromoModalService.PromoView update(@PathVariable Long id, @RequestBody PromoModalService.PromoRequest request) {
  return promo.update(id, request);
 }

 @DeleteMapping("/admin/promo-modal/{id}")
 public ResponseEntity<Void> delete(@PathVariable Long id) {
  promo.delete(id);
  return ResponseEntity.noContent().build();
 }

 @Deprecated
 @PutMapping("/admin/promo-modal")
 public PromoModalService.PromoView updateLegacy(@RequestBody PromoModalService.PromoRequest request) {
  return promo.updateLegacy(request);
 }
}
