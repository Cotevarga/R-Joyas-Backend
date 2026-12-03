package cl.rjoyas.service;

import cl.rjoyas.entity.AboutContent;
import cl.rjoyas.repository.AboutContentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@Service
public class AboutContentService {
 private final AboutContentRepository repository;

 public AboutContentService(AboutContentRepository repository) { this.repository = repository; }

 public record AboutRequest(String heroTitle, String heroIntro, String historyTitle, String historyParagraphOne,
  String historyParagraphTwo, String qualityTitle, String qualityParagraphOne, String qualityParagraphTwo,
  String passionTitle, String passionParagraphOne, String passionParagraphTwo, String quote) {}
 public record AboutView(Long id, String heroTitle, String heroIntro, String historyTitle, String historyParagraphOne,
  String historyParagraphTwo, String qualityTitle, String qualityParagraphOne, String qualityParagraphTwo,
  String passionTitle, String passionParagraphOne, String passionParagraphTwo, String quote, LocalDateTime updatedAt) {}

 @Transactional(readOnly = true)
 public AboutView get() {
  return repository.findFirstByOrderByIdAsc().map(this::view)
   .orElseThrow(() -> new NoSuchElementException("El contenido de Quiénes Somos no está inicializado"));
 }

 @Transactional
 public AboutView update(AboutRequest request) {
  if (request == null) throw new IllegalArgumentException("El contenido es obligatorio");
  requireText(request.heroTitle(), "El título principal es obligatorio");
  requireText(request.historyTitle(), "El título de historia es obligatorio");
  requireText(request.qualityTitle(), "El título de calidad es obligatorio");
  requireText(request.passionTitle(), "El título de pasión es obligatorio");
  AboutContent content = repository.findFirstByOrderByIdAsc()
   .orElseThrow(() -> new NoSuchElementException("El contenido de Quiénes Somos no está inicializado"));
  content.setHeroTitle(request.heroTitle().trim());
  content.setHeroIntro(text(request.heroIntro()));
  content.setHistoryTitle(request.historyTitle().trim());
  content.setHistoryParagraphOne(text(request.historyParagraphOne()));
  content.setHistoryParagraphTwo(text(request.historyParagraphTwo()));
  content.setQualityTitle(request.qualityTitle().trim());
  content.setQualityParagraphOne(text(request.qualityParagraphOne()));
  content.setQualityParagraphTwo(text(request.qualityParagraphTwo()));
  content.setPassionTitle(request.passionTitle().trim());
  content.setPassionParagraphOne(text(request.passionParagraphOne()));
  content.setPassionParagraphTwo(text(request.passionParagraphTwo()));
  content.setQuote(text(request.quote()));
  return view(repository.save(content));
 }

 private String text(String value) { return value == null ? "" : value.trim(); }
 private void requireText(String value, String message) { if (value == null || value.isBlank()) throw new IllegalArgumentException(message); }
 private AboutView view(AboutContent content) {
  return new AboutView(content.getId(), content.getHeroTitle(), content.getHeroIntro(), content.getHistoryTitle(),
   content.getHistoryParagraphOne(), content.getHistoryParagraphTwo(), content.getQualityTitle(),
   content.getQualityParagraphOne(), content.getQualityParagraphTwo(), content.getPassionTitle(),
   content.getPassionParagraphOne(), content.getPassionParagraphTwo(), content.getQuote(), content.getUpdatedAt());
 }
}
