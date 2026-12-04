package cl.rjoyas.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageStorageServiceTest {
 @Test
 void requiresCloudinaryConfigurationInProduction() {
  ImageStorageService service=new ImageStorageService(RestClient.builder());
  ReflectionTestUtils.setField(service,"cloudinaryRequired",true);
  assertThrows(IllegalStateException.class,service::validateStorageConfiguration);
 }

 @Test
 void permitsLocalImageStorageForDevelopment(@TempDir Path directory) throws Exception {
  ImageStorageService service=new ImageStorageService(RestClient.builder());
  ReflectionTestUtils.setField(service,"localDirectory",directory.toString());
  MockMultipartFile image=new MockMultipartFile("image","piece.jpg","image/jpeg",new byte[]{1,2,3});

  ImageStorageService.StoredImage stored=service.store(image);

  assertEquals("local",stored.storage());
  assertTrue(stored.imageUrl().startsWith("/uploads/fotos/"));
  try(var files=Files.list(directory)) {
   assertEquals(1,files.count());
  }
 }

 @Test
 void permitsLocalVideoStorageForDevelopment(@TempDir Path directory) throws Exception {
  ImageStorageService service=new ImageStorageService(RestClient.builder());
  ReflectionTestUtils.setField(service,"localDirectory",directory.toString());
  MockMultipartFile video=new MockMultipartFile("video","campaign.mp4","video/mp4",new byte[]{1,2,3});

  ImageStorageService.StoredVideo stored=service.storeVideo(video);

  assertEquals("local",stored.storage());
  assertTrue(stored.videoUrl().matches("/uploads/fotos/[a-f0-9-]+\\.mp4"));
  try(var files=Files.list(directory)) {
   assertEquals(1,files.count());
  }
 }

 @Test
 void rejectsUnsupportedVideoFormats() {
  ImageStorageService service=new ImageStorageService(RestClient.builder());
  MockMultipartFile video=new MockMultipartFile("video","campaign.avi","video/x-msvideo",new byte[]{1,2,3});

  assertThrows(IllegalArgumentException.class,()->service.storeVideo(video));
 }
}
