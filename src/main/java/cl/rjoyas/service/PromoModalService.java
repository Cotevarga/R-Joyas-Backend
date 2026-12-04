package cl.rjoyas.service;

import cl.rjoyas.entity.PromoModal;
import cl.rjoyas.repository.PromoModalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromoModalService {
 private final PromoModalRepository repository;

 public PromoModalService(PromoModalRepository repository) { this.repository = repository; }

 public record PromoRequest(boolean active, String title, String description, String imageUrl,
                            String buttonText, String targetUrl) {}
 public record PromoView(boolean active, String title, String description, String imageUrl,
                         String buttonText, String targetUrl) {}

 @Transactional(readOnly = true)
 public PromoView publicPromo() {
  return repository.findById(1L).map(this::view).orElse(null);
 }

 @Transactional(readOnly = true)
 public PromoView adminPromo() { return publicPromo(); }

 @Transactional
 public PromoView update(PromoRequest request) {
  if (request == null || blank(request.title()) || blank(request.buttonText()) || blank(request.targetUrl()))
   throw new IllegalArgumentException("Título, botón y destino son obligatorios");
  PromoModal modal = repository.findById(1L).orElseGet(PromoModal::new);
  modal.setId(1L);
  modal.setActive(request.active());
  modal.setTitle(request.title().trim());
  modal.setDescription(request.description() == null ? "" : request.description().trim());
  modal.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim());
  modal.setButtonText(request.buttonText().trim());
  modal.setTargetUrl(request.targetUrl().trim());
  return view(repository.save(modal));
 }

 private boolean blank(String value) { return value == null || value.isBlank(); }
 private PromoView view(PromoModal modal) {
  return new PromoView(modal.isActive(), modal.getTitle(), modal.getDescription(),
   modal.getImageUrl(), modal.getButtonText(), modal.getTargetUrl());
 }
}
