package cl.rjoyas.controller;

import cl.rjoyas.service.AdminUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class AdminUserController {
 private final AdminUserService users;
 public AdminUserController(AdminUserService users){this.users=users;}
 @GetMapping public List<AdminUserService.UserView> list(){return users.list();}
 @PostMapping public ResponseEntity<AdminUserService.UserView> create(@RequestBody AdminUserService.UserRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(users.create(request));
 }
 @PutMapping("/{id}") public AdminUserService.UserView update(@PathVariable Long id,@RequestBody AdminUserService.UserRequest request){
  return users.update(id,request);
 }
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){users.delete(id);return ResponseEntity.noContent().build();}
}
