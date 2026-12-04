package cl.rjoyas.controller;

import cl.rjoyas.service.BlogPostService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/blog")
public class BlogController {
 private final BlogPostService blog;
 public BlogController(BlogPostService blog) { this.blog = blog; }

 @GetMapping
 public List<BlogPostService.BlogView> list() { return blog.publicList(); }

 @GetMapping("/{slug}")
 public BlogPostService.BlogView bySlug(@PathVariable String slug) { return blog.publicBySlug(slug); }
}
