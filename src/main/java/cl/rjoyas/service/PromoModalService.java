package cl.rjoyas.service;

import cl.rjoyas.entity.PromoModal;
import cl.rjoyas.repository.PromoModalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class PromoModalService {
 private final PromoModalRepository repository;

 public PromoModalService(PromoModalRepository repository) { this.repository = repository; }

 public record PromoRequest(boolean active, String title, String subtitle, String description, String imageUrl,
                            String buttonText, String buttonUrl, String targetUrl) {}
 public record PromoView(Long id, boolean active, String title, String subtitle, String description, String imageUrl,
                         String buttonText, String buttonUrl, String targetUrl) {}

 @Transactional(readOnly = true)
 public List<PromoView> publicPromos() {
  return repository.findByActiveTrueOrderByIdAsc().stream().map(this::view).toList();
 }

 @Transactional(readOnly = true)
 public List<PromoView> adminPromos() {
  return repository.findAllByOrderByIdAsc().stream().map(this::view).toList();
 }

 @Transactional
 public PromoView create(PromoRequest request) { return save(null, request); }

 @Transactional
 public PromoView update(Long id, PromoRequest request) { return save(id, request); }

 @Transactional
 public PromoView updateLegacy(PromoRequest request) { return save(1L, request); }

 @Transactional
 public void delete(Long id) {
  repository.delete(repository.findById(id)
   .orElseThrow(() -> new NoSuchElementException("Ventana promocional no encontrada")));
 }

 private PromoView save(Long id, PromoRequest request) {
  if (request == null || blank(request.imageUrl()))
   throw new IllegalArgumentException("La imagen de la ventana promocional es obligatoria");
  PromoModal modal;
  if (id == null) {
   modal = new PromoModal();
   modal.setId(repository.findHighestId() + 1);
  } else {
   modal = repository.findById(id).orElseGet(() -> {
    if (id == 1L) {
     PromoModal legacy = new PromoModal();
     legacy.setId(1L);
     return legacy;
    }
    throw new NoSuchElementException("Ventana promocional no encontrada");
   });
  }
  modal.setActive(request.active());
  modal.setTitle(optionalText(request.title()));
  modal.setSubtitle(optionalText(request.subtitle()));
  modal.setDescription(optionalText(request.description()));
  modal.setImageUrl(request.imageUrl().trim());
  modal.setButtonText(optionalText(request.buttonText()));
  modal.setTargetUrl(preferredText(request.buttonUrl(), request.targetUrl()));
  return view(repository.save(modal));
 }

 private boolean blank(String value) { return value == null || value.isBlank(); }
 private String optionalText(String value) { return blank(value) ? "" : value.trim(); }
 private String preferredText(String primary, String legacy) {
  return blank(primary) ? optionalText(legacy) : optionalText(primary);
 }
 private PromoView view(PromoModal modal) {
  return new PromoView(modal.getId(), modal.isActive(), modal.getTitle(), modal.getSubtitle(), modal.getDescription(),
   modal.getImageUrl(), modal.getButtonText(), modal.getTargetUrl(), modal.getTargetUrl());
 }
}
