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
 private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
 private static final long MAX_VIDEO_SIZE = 100L * 1024 * 1024;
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
 public record StoredVideo(String videoUrl,String storage){}
 private record StoredFile(String url,String storage){}

 @PostConstruct
 void validateStorageConfiguration(){
  if(requiresCloudinary()&&!configured())
   throw new IllegalStateException("Cloudinary es obligatorio en producción. Configure CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET.");
 }

 public StoredImage store(MultipartFile image){
  StoredFile file=storeFile(image,false);
  return new StoredImage(file.url(),file.storage());
 }

 public StoredVideo storeVideo(MultipartFile video){
  StoredFile file=storeFile(video,true);
  return new StoredVideo(file.url(),file.storage());
 }

 private StoredFile storeFile(MultipartFile file,boolean video){
  String mediaName=video?"video":"imagen";
  if(file==null||file.isEmpty())throw new IllegalArgumentException("Seleccione un "+mediaName);
  long maxSize=video?MAX_VIDEO_SIZE:MAX_IMAGE_SIZE;
  if(file.getSize()>maxSize)
   throw new IllegalArgumentException("El "+mediaName+" no puede superar "+(video?"100 MB":"10 MB"));
  String contentType=file.getContentType();
  String allowedTypes=video?"video/(mp4|webm)":"image/(jpeg|png|webp|gif)";
  if(contentType==null||!contentType.matches(allowedTypes))
   throw new IllegalArgumentException("Formato de "+mediaName+" no permitido");
  if(configured())return uploadCloudinary(file,video);
  if(partiallyConfigured())throw new IllegalStateException("Configure CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET juntos");
  if(requiresCloudinary())throw new IllegalStateException("El almacenamiento local de medios está deshabilitado en producción; configure Cloudinary");
  return saveLocal(file,video);
 }

 private StoredFile uploadCloudinary(MultipartFile file,boolean video){
  try{
   long timestamp=Instant.now().getEpochSecond();
   String signature=sha1("folder="+folder+"&timestamp="+timestamp+apiSecret);
   ByteArrayResource resource=new ByteArrayResource(file.getBytes()){
    @Override public String getFilename(){return safeFilename(file.getOriginalFilename(),video,file.getContentType());}
   };
   MultiValueMap<String,Object> form=new LinkedMultiValueMap<>();
   form.add("file",resource);form.add("api_key",apiKey);form.add("timestamp",String.valueOf(timestamp));
   form.add("folder",folder);form.add("signature",signature);
   Map<?,?> response=restClient.post().uri("https://api.cloudinary.com/v1_1/"+cloudName+"/"+(video?"video":"image")+"/upload")
    .contentType(MediaType.MULTIPART_FORM_DATA).body(form).retrieve().body(Map.class);
   Object secureUrl=response==null?null:response.get("secure_url");
   if(!(secureUrl instanceof String url)||url.isBlank())throw new IllegalStateException("Cloudinary returned no secure media URL");
   return new StoredFile(url,"cloudinary");
  }catch(IOException ex){throw new IllegalStateException("Could not read uploaded media",ex);}
 }

 private StoredFile saveLocal(MultipartFile file,boolean video){
  try{
   Path directory=Path.of(localDirectory).toAbsolutePath().normalize();
   Files.createDirectories(directory);
   String filename=safeFilename(file.getOriginalFilename(),video,file.getContentType());
   Path target=directory.resolve(filename).normalize();
   if(!target.getParent().equals(directory))throw new IllegalArgumentException("Invalid image filename");
   file.transferTo(target);
   return new StoredFile("/uploads/fotos/"+filename,"local");
  }catch(IOException ex){throw new IllegalStateException("Could not save uploaded media locally",ex);}
 }

 private boolean configured(){return !blank(cloudName)&&!blank(apiKey)&&!blank(apiSecret);}
 private boolean partiallyConfigured(){return !blank(cloudName)||!blank(apiKey)||!blank(apiSecret);}
 private boolean requiresCloudinary(){
  return cloudinaryRequired||!blank(renderServiceId)||"true".equalsIgnoreCase(renderFlag);
 }
 private boolean blank(String value){return value==null||value.isBlank();}
 private String safeFilename(String original,boolean video,String contentType){
  String suffix=original==null?"image":Path.of(original).getFileName().toString().replaceAll("[^A-Za-z0-9._-]","_");
  int dot=suffix.lastIndexOf('.');
  String extension=dot<0?"":suffix.substring(dot).toLowerCase(java.util.Locale.ROOT);
  if(video){
   extension="video/webm".equals(contentType)?".webm":".mp4";
  }else if(!extension.matches("\\.(jpg|jpeg|png|webp|gif)"))extension=".jpg";
  return UUID.randomUUID()+extension;
 }
 private String sha1(String value){
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
  catch(Exception ex){throw new IllegalStateException("Could not sign Cloudinary upload",ex);}
 }
}
