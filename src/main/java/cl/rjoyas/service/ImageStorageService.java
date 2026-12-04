package cl.rjoyas.service;

import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PostConstruct;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.ByteArrayResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class ImageStorageService {
 private final RestClient restClient;
 @Value("${CLOUDINARY_CLOUD_NAME:}") private String cloudName;
 @Value("${CLOUDINARY_API_KEY:}") private String apiKey;
 @Value("${CLOUDINARY_API_SECRET:}") private String apiSecret;
 @Value("${CLOUDINARY_FOLDER:r-joyas}") private String folder;
 @Value("${app.fotos.dir}") private String localDirectory;
 @Value("${app.storage.require-cloudinary:false}") private boolean cloudinaryRequired;
 @Value("${RENDER_SERVICE_ID:}") private String renderServiceId;
 @Value("${RENDER:}") private String renderFlag;

 public ImageStorageService(RestClient.Builder builder){this.restClient=builder.build();}

 public record StoredImage(String imageUrl,String storage){}

 @PostConstruct
 void validateStorageConfiguration(){
  if(requiresCloudinary()&&!configured())
   throw new IllegalStateException("Cloudinary es obligatorio en producción. Configure CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET.");
 }

 public StoredImage store(MultipartFile image){
  if(image==null||image.isEmpty())throw new IllegalArgumentException("Seleccione una imagen");
  if(image.getSize()>10*1024*1024)throw new IllegalArgumentException("La imagen no puede superar 10 MB");
  String contentType=image.getContentType();
  if(contentType==null||!contentType.matches("image/(jpeg|png|webp|gif)"))
   throw new IllegalArgumentException("Formato de imagen no permitido");
  if(configured())return uploadCloudinary(image);
  if(partiallyConfigured())throw new IllegalStateException("Configure CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET juntos");
  if(requiresCloudinary())throw new IllegalStateException("El almacenamiento local de imágenes está deshabilitado en producción; configure Cloudinary");
  return saveLocal(image);
 }

 private StoredImage uploadCloudinary(MultipartFile image){
  try{
   long timestamp=Instant.now().getEpochSecond();
   String signature=sha1("folder="+folder+"&timestamp="+timestamp+apiSecret);
   ByteArrayResource file=new ByteArrayResource(image.getBytes()){
    @Override public String getFilename(){return safeFilename(image.getOriginalFilename());}
   };
   MultiValueMap<String,Object> form=new LinkedMultiValueMap<>();
   form.add("file",file);form.add("api_key",apiKey);form.add("timestamp",String.valueOf(timestamp));
   form.add("folder",folder);form.add("signature",signature);
   Map<?,?> response=restClient.post().uri("https://api.cloudinary.com/v1_1/"+cloudName+"/image/upload")
    .contentType(MediaType.MULTIPART_FORM_DATA).body(form).retrieve().body(Map.class);
   Object secureUrl=response==null?null:response.get("secure_url");
   if(!(secureUrl instanceof String url)||url.isBlank())throw new IllegalStateException("Cloudinary returned no secure image URL");
   return new StoredImage(url,"cloudinary");
  }catch(IOException ex){throw new IllegalStateException("Could not read uploaded image",ex);}
 }

 private StoredImage saveLocal(MultipartFile image){
  try{
   Path directory=Path.of(localDirectory).toAbsolutePath().normalize();
   Files.createDirectories(directory);
   String filename=safeFilename(image.getOriginalFilename());
   Path target=directory.resolve(filename).normalize();
   if(!target.getParent().equals(directory))throw new IllegalArgumentException("Invalid image filename");
   image.transferTo(target);
   return new StoredImage("/uploads/fotos/"+filename,"local");
  }catch(IOException ex){throw new IllegalStateException("Could not save uploaded image locally",ex);}
 }

 private boolean configured(){return !blank(cloudName)&&!blank(apiKey)&&!blank(apiSecret);}
 private boolean partiallyConfigured(){return !blank(cloudName)||!blank(apiKey)||!blank(apiSecret);}
 private boolean requiresCloudinary(){
  return cloudinaryRequired||!blank(renderServiceId)||"true".equalsIgnoreCase(renderFlag);
 }
 private boolean blank(String value){return value==null||value.isBlank();}
 private String safeFilename(String original){
  String suffix=original==null?"image":Path.of(original).getFileName().toString().replaceAll("[^A-Za-z0-9._-]","_");
  int dot=suffix.lastIndexOf('.');
  String extension=dot<0?"":suffix.substring(dot).toLowerCase(java.util.Locale.ROOT);
  if(!extension.matches("\\.(jpg|jpeg|png|webp|gif)"))extension=".jpg";
  return UUID.randomUUID()+extension;
 }
 private String sha1(String value){
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
  catch(Exception ex){throw new IllegalStateException("Could not sign Cloudinary upload",ex);}
 }
}
