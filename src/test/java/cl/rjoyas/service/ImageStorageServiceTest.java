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
}
