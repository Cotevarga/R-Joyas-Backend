package cl.rjoyas.controller;

import cl.rjoyas.service.ContactMessageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class ContactMessageController {
 private final ContactMessageService messages;
 public ContactMessageController(ContactMessageService messages){this.messages=messages;}
 @PostMapping("/contact-messages")
 public ResponseEntity<ContactMessageService.MessageView> create(@RequestBody ContactMessageService.MessageRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(messages.create(request));
 }
 @GetMapping("/admin/contact-messages")
 public List<ContactMessageService.MessageView> list(){return messages.list();}
 @PatchMapping("/admin/contact-messages/{id}")
 public ContactMessageService.MessageView update(@PathVariable Long id,@RequestParam String status){return messages.updateStatus(id,status);}
}
