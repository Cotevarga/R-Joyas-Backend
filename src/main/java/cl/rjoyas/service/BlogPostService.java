package cl.rjoyas.service;

import cl.rjoyas.entity.BlogPost;
import cl.rjoyas.repository.BlogPostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class BlogPostService {
 private final BlogPostRepository repository;

 public BlogPostService(BlogPostRepository repository) { this.repository = repository; }

 public record BlogRequest(String slug, String title, String category, String excerpt, String content,
  String imageUrl, boolean published) {}
 public record BlogView(Long id, String slug, String title, String category, String excerpt, String content,
  String imageUrl, boolean published, LocalDateTime createdAt, LocalDateTime updatedAt) {}

 @Transactional(readOnly = true)
 public List<BlogView> publicList() { return repository.findByPublishedTrueOrderByCreatedAtAsc().stream().map(this::view).toList(); }

 @Transactional(readOnly = true)
 public BlogView publicBySlug(String slug) {
  return repository.findBySlug(slug).filter(BlogPost::isPublished).map(this::view)
   .orElseThrow(() -> new NoSuchElementException("Artículo no encontrado"));
 }

 @Transactional(readOnly = true)
 public List<BlogView> adminList() { return repository.findAllByOrderByUpdatedAtDesc().stream().map(this::view).toList(); }

 @Transactional
 public BlogView create(BlogRequest request) { return save(null, request); }

 @Transactional
 public BlogView update(Long id, BlogRequest request) { return save(id, request); }

 @Transactional
 public void delete(Long id) {
  repository.delete(repository.findById(id).orElseThrow(() -> new NoSuchElementException("Artículo no encontrado")));
 }

 private BlogView save(Long id, BlogRequest request) {
  if (request == null) throw new IllegalArgumentException("Los datos del artículo son obligatorios");
  if (blank(request.title()) || blank(request.category()) || blank(request.excerpt()) || blank(request.content()))
   throw new IllegalArgumentException("Título, tema, resumen y contenido son obligatorios");
  BlogPost post = id == null ? new BlogPost() : repository.findById(id)
   .orElseThrow(() -> new NoSuchElementException("Artículo no encontrado"));
  String slug = blank(request.slug()) ? slug(request.title()) : slug(request.slug());
  if (repository.findBySlug(slug).filter(existing -> !existing.getId().equals(id)).isPresent())
   throw new IllegalArgumentException("Ya existe un artículo con ese slug");
  post.setSlug(slug);
  post.setTitle(request.title().trim());
  post.setCategory(request.category().trim());
  post.setExcerpt(request.excerpt().trim());
  post.setContent(request.content().trim());
  post.setImageUrl(blank(request.imageUrl()) ? null : request.imageUrl().trim());
  post.setPublished(request.published());
  return view(repository.save(post));
 }

 private boolean blank(String value) { return value == null || value.isBlank(); }
 private String slug(String value) {
  String normalized = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
  String result = normalized.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
  if (result.isBlank()) throw new IllegalArgumentException("El slug del artículo no es válido");
  return result;
 }
 private BlogView view(BlogPost post) {
  return new BlogView(post.getId(), post.getSlug(), post.getTitle(), post.getCategory(), post.getExcerpt(),
   post.getContent(), post.getImageUrl(), post.isPublished(), post.getCreatedAt(), post.getUpdatedAt());
 }
}
