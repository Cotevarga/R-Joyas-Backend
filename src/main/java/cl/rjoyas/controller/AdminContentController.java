package cl.rjoyas.controller;

import cl.rjoyas.service.AboutContentService;
import cl.rjoyas.service.BlogPostService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"}, allowCredentials = "true")
public class AdminContentController {
 private final AboutContentService about;
 private final BlogPostService blog;

 public AdminContentController(AboutContentService about, BlogPostService blog) {
  this.about = about;
  this.blog = blog;
 }

 @PutMapping("/content/about")
 public AboutContentService.AboutView updateAbout(@RequestBody AboutContentService.AboutRequest request) {
  return about.update(request);
 }

 @GetMapping("/blog")
 public List<BlogPostService.BlogView> listBlogPosts() { return blog.adminList(); }

 @PostMapping("/blog")
 public ResponseEntity<BlogPostService.BlogView> createBlogPost(@RequestBody BlogPostService.BlogRequest request) {
  return ResponseEntity.status(HttpStatus.CREATED).body(blog.create(request));
 }

 @PutMapping("/blog/{id}")
 public BlogPostService.BlogView updateBlogPost(@PathVariable Long id, @RequestBody BlogPostService.BlogRequest request) {
  return blog.update(id, request);
 }

 @DeleteMapping("/blog/{id}")
 public ResponseEntity<Void> deleteBlogPost(@PathVariable Long id) {
  blog.delete(id);
  return ResponseEntity.noContent().build();
 }
}
