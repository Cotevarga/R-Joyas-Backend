package cl.rjoyas.service;

import cl.rjoyas.entity.ContactMessage;
import cl.rjoyas.repository.ContactMessageRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class ContactMessageService {
 private final ContactMessageRepository messages;
 public ContactMessageService(ContactMessageRepository messages){this.messages=messages;}
 public record MessageRequest(String name,String email,String phone,String type,String message){}
 public record MessageView(Long id,String name,String email,String phone,String type,String message,String status,LocalDateTime createdAt){}

 @Transactional
 public MessageView create(MessageRequest request){
  if(request==null||blank(request.name())||blank(request.email())||blank(request.message()))
   throw new IllegalArgumentException("Nombre, correo y mensaje son obligatorios");
  if(!request.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw new IllegalArgumentException("Correo inválido");
  String type=request.type()==null?"consulta":request.type().toLowerCase(Locale.ROOT);
  if(!List.of("consulta","reclamo").contains(type))throw new IllegalArgumentException("Tipo de mensaje inválido");
  ContactMessage message=new ContactMessage();message.setName(request.name().trim());message.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
  message.setPhone(request.phone());message.setType(type);message.setMessage(request.message().trim());
  return view(messages.save(message));
 }
 @Transactional(readOnly=true)
 public List<MessageView> list(){return messages.findAll(Sort.by(Sort.Direction.DESC,"createdAt")).stream().map(this::view).toList();}
 @Transactional
 public MessageView updateStatus(Long id,String status){
  if(status==null||!List.of("NUEVO","EN_REVISION","RESUELTO").contains(status.toUpperCase(Locale.ROOT)))
   throw new IllegalArgumentException("Estado de mensaje inválido");
  ContactMessage message=messages.findById(id).orElseThrow(()->new NoSuchElementException("Mensaje no encontrado"));
  message.setStatus(status.toUpperCase(Locale.ROOT));return view(messages.save(message));
 }
 private boolean blank(String value){return value==null||value.isBlank();}
 private MessageView view(ContactMessage message){return new MessageView(message.getId(),message.getName(),message.getEmail(),message.getPhone(),message.getType(),message.getMessage(),message.getStatus(),message.getCreatedAt());}
}
