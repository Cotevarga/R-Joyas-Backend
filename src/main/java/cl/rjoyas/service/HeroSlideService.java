package cl.rjoyas.service;

import cl.rjoyas.entity.HeroSlide;
import cl.rjoyas.repository.HeroSlideRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class HeroSlideService {
 private final HeroSlideRepository repository;

 public HeroSlideService(HeroSlideRepository repository) { this.repository = repository; }

 public record SlideRequest(String title, String subtitle, String imageUrl, String mediaType, String buttonText,
                            String buttonUrl, String targetUrl, int sortOrder, boolean active) {}
 public record SlideView(Long id, String title, String subtitle, String imageUrl, String mediaType, String buttonText,
                         String buttonUrl, String targetUrl, int sortOrder, boolean active) {}

 @Transactional(readOnly = true)
 public List<SlideView> publicSlides() {
  return repository.findByActiveTrueOrderBySortOrderAscIdAsc().stream().map(this::view).toList();
 }

 @Transactional(readOnly = true)
 public List<SlideView> adminSlides() {
  return repository.findAllByOrderBySortOrderAscIdAsc().stream().map(this::view).toList();
 }

 @Transactional
 public SlideView create(SlideRequest request) { return save(null, request); }

 @Transactional
 public SlideView update(Long id, SlideRequest request) { return save(id, request); }

 @Transactional
 public List<SlideView> reorder(List<Long> orderedIds) {
  if (orderedIds == null || orderedIds.isEmpty() || new HashSet<>(orderedIds).size() != orderedIds.size())
   throw new IllegalArgumentException("La lista de orden debe contener IDs únicos");
  List<HeroSlide> slides = repository.findAllByOrderBySortOrderAscIdAsc();
  if (slides.size() != orderedIds.size() || !slides.stream().map(HeroSlide::getId).collect(java.util.stream.Collectors.toSet()).equals(new HashSet<>(orderedIds)))
   throw new IllegalArgumentException("La lista debe incluir todos los slides existentes");
  var byId = slides.stream().collect(java.util.stream.Collectors.toMap(HeroSlide::getId, slide -> slide));
  for (int index = 0; index < orderedIds.size(); index++) byId.get(orderedIds.get(index)).setSortOrder(index);
  return repository.saveAll(slides).stream().sorted(java.util.Comparator.comparingInt(HeroSlide::getSortOrder)).map(this::view).toList();
 }

 @Transactional
 public void delete(Long id) {
  repository.delete(repository.findById(id).orElseThrow(() -> new NoSuchElementException("Slide no encontrado")));
 }

 private SlideView save(Long id, SlideRequest request) {
  if (request == null || blank(request.imageUrl()))
   throw new IllegalArgumentException("La imagen o video del slide es obligatorio");
  if (request.sortOrder() < 0) throw new IllegalArgumentException("El orden no puede ser negativo");
  HeroSlide slide = id == null ? new HeroSlide() : repository.findById(id)
   .orElseThrow(() -> new NoSuchElementException("Slide no encontrado"));
  slide.setTitle(optionalText(request.title()));
  slide.setSubtitle(optionalText(request.subtitle()));
  slide.setImageUrl(request.imageUrl().trim());
  slide.setMediaType(normalizeMediaType(request.mediaType()));
  slide.setButtonText(optionalText(request.buttonText()));
  slide.setTargetUrl(preferredText(request.buttonUrl(), request.targetUrl()));
  slide.setSortOrder(request.sortOrder());
  slide.setActive(request.active());
  return view(repository.save(slide));
 }

 private boolean blank(String value) { return value == null || value.isBlank(); }
 private String optionalText(String value) { return blank(value) ? "" : value.trim(); }
 private String preferredText(String primary, String legacy) {
  return blank(primary) ? optionalText(legacy) : optionalText(primary);
 }
 private String normalizeMediaType(String mediaType) {
  String normalized = blank(mediaType) ? "IMAGE" : mediaType.trim().toUpperCase(java.util.Locale.ROOT);
  if (!normalized.equals("IMAGE") && !normalized.equals("VIDEO"))
   throw new IllegalArgumentException("El tipo de medio debe ser IMAGE o VIDEO");
  return normalized;
 }
 private SlideView view(HeroSlide slide) {
  return new SlideView(slide.getId(), slide.getTitle(), slide.getSubtitle(), slide.getImageUrl(), slide.getMediaType(),
   slide.getButtonText(), slide.getTargetUrl(), slide.getTargetUrl(), slide.getSortOrder(), slide.isActive());
 }
}
