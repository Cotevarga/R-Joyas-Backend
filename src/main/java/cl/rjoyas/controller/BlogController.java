package cl.rjoyas.controller;

import cl.rjoyas.service.BlogPostService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/blog")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"}, allowCredentials = "true")
public class BlogController {
 private final BlogPostService blog;
 public BlogController(BlogPostService blog) { this.blog = blog; }

 @GetMapping
 public List<BlogPostService.BlogView> list() { return blog.publicList(); }

 @GetMapping("/{slug}")
 public BlogPostService.BlogView bySlug(@PathVariable String slug) { return blog.publicBySlug(slug); }
}
