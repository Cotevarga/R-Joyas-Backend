package cl.rjoyas.controller;

import cl.rjoyas.service.HeroSlideService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class HeroSlideController {
 private final HeroSlideService slides;

 public HeroSlideController(HeroSlideService slides) { this.slides = slides; }

 @GetMapping("/hero-slides")
 public List<HeroSlideService.SlideView> publicSlides() { return slides.publicSlides(); }

 @GetMapping("/admin/hero-slides")
 public List<HeroSlideService.SlideView> adminSlides() { return slides.adminSlides(); }

 @PostMapping("/admin/hero-slides")
 public ResponseEntity<HeroSlideService.SlideView> create(@RequestBody HeroSlideService.SlideRequest request) {
  return ResponseEntity.status(HttpStatus.CREATED).body(slides.create(request));
 }

 @PutMapping("/admin/hero-slides/{id}")
 public HeroSlideService.SlideView update(@PathVariable Long id, @RequestBody HeroSlideService.SlideRequest request) {
  return slides.update(id, request);
 }

 @PutMapping("/admin/hero-slides/reorder")
 public List<HeroSlideService.SlideView> reorder(@RequestBody List<Long> orderedIds) { return slides.reorder(orderedIds); }

 @DeleteMapping("/admin/hero-slides/{id}")
 public ResponseEntity<Void> delete(@PathVariable Long id) {
  slides.delete(id);
  return ResponseEntity.noContent().build();
 }
}
