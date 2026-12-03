package cl.rjoyas.controller;

import cl.rjoyas.service.AboutContentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/content")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"}, allowCredentials = "true")
public class ContentController {
 private final AboutContentService content;
 public ContentController(AboutContentService content) { this.content = content; }

 @GetMapping("/about")
 public AboutContentService.AboutView about() { return content.get(); }
}
