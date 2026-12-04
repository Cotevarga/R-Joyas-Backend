package cl.rjoyas.controller;

import cl.rjoyas.service.AboutContentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/content")
public class ContentController {
 private final AboutContentService content;
 public ContentController(AboutContentService content) { this.content = content; }

 @GetMapping("/about")
 public AboutContentService.AboutView about() { return content.get(); }
}
