package cl.rjoyas.controller;

import cl.rjoyas.service.ImageStorageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/media")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class ImageStorageController {
 private final ImageStorageService storage;
 public ImageStorageController(ImageStorageService storage){this.storage=storage;}
 @PostMapping("/images")
 public ImageStorageService.StoredImage upload(@RequestParam("image") MultipartFile image){return storage.store(image);}
}
