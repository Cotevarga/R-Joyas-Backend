package cl.rjoyas;

import cl.rjoyas.repository.UserRepository;
import cl.rjoyas.service.AdminUserService;
import cl.rjoyas.service.ContactMessageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminUserAndContactTest {
 @Autowired AdminUserService adminUsers;
 @Autowired UserRepository users;
 @Autowired PasswordEncoder passwords;
 @Autowired ContactMessageService messages;

 @Test void createsAndUpdatesUsersWithoutExposingPasswordHashes(){
  String email="admin-crud-"+UUID.randomUUID()+"@rjoyas.test";
  var created=adminUsers.create(new AdminUserService.UserRequest("Cliente CRUD",email,"strong-test-password","customer","123456785","+56911112222"));
  assertEquals("customer",created.role());
  var stored=users.findById(created.id()).orElseThrow();
  assertTrue(passwords.matches("strong-test-password",stored.getPasswordHash()));
  var updated=adminUsers.update(created.id(),new AdminUserService.UserRequest("Cliente Actualizado",email,"","admin","123456785","+56911112222"));
  assertEquals("admin",updated.role());
  assertFalse(updated.toString().contains("strong-test-password"));
 }

 @Test void validatesAndTracksContactMessages(){
  var message=messages.create(new ContactMessageService.MessageRequest("Cliente","cliente@example.cl","+56912345678","reclamo","Consulta de prueba"));
  assertEquals("reclamo",message.type());
  assertEquals("NUEVO",message.status());
  assertEquals("RESUELTO",messages.updateStatus(message.id(),"resuelto").status());
  assertThrows(IllegalArgumentException.class,()->messages.create(new ContactMessageService.MessageRequest("Cliente","correo-invalid","", "otro","Texto")));
 }
}
