package cl.rjoyas.controller;

import cl.rjoyas.service.ImageStorageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/media")
public class ImageStorageController {
 private final ImageStorageService storage;
 public ImageStorageController(ImageStorageService storage){this.storage=storage;}
 @PostMapping("/images")
 public ImageStorageService.StoredImage upload(@RequestParam("image") MultipartFile image){return storage.store(image);}
 @PostMapping("/videos")
 public ImageStorageService.StoredVideo uploadVideo(@RequestParam("video") MultipartFile video){return storage.storeVideo(video);}
}
