package cl.rjoyas.config;

import cl.rjoyas.entity.HeroSlide;
import cl.rjoyas.entity.PromoModal;
import cl.rjoyas.repository.HeroSlideRepository;
import cl.rjoyas.repository.PromoModalRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class HeroPromoDataInitializer implements CommandLineRunner {
 private final HeroSlideRepository slides;
 private final PromoModalRepository promo;

 public HeroPromoDataInitializer(HeroSlideRepository slides, PromoModalRepository promo) {
  this.slides = slides;
  this.promo = promo;
 }

 @Override
 @Transactional
 public void run(String... args) {
  if (slides.count() == 0) {
   HeroSlide slide = new HeroSlide();
   slide.setTitle("Plata 925 para momentos inolvidables");
   slide.setSubtitle("Diseño y elegancia para todos los días");
   slide.setImageUrl("/uploads/fotos/A001.jpg");
   slide.setButtonText("Descubrir colección");
   slide.setTargetUrl("/catalogo");
   slide.setSortOrder(0);
   slide.setActive(true);
   slides.save(slide);
  }
  if (!promo.existsById(1L)) {
   PromoModal modal = new PromoModal();
   modal.setId(1L);
   modal.setActive(true);
   modal.setTitle("Una joya para cada momento");
   modal.setDescription("Descubre piezas de Plata Nacional 925 seleccionadas para acompañarte.");
   modal.setImageUrl("/uploads/fotos/A001.jpg");
   modal.setButtonText("Ver colección");
   modal.setTargetUrl("/catalogo");
   promo.save(modal);
  }
 }
}
