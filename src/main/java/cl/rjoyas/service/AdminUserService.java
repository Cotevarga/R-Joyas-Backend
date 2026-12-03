package cl.rjoyas.service;

import cl.rjoyas.entity.User;
import cl.rjoyas.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class AdminUserService {
 private final UserRepository users;
 private final PasswordEncoder passwords;
 public AdminUserService(UserRepository users,PasswordEncoder passwords){this.users=users;this.passwords=passwords;}
 public record UserRequest(String name,String email,String password,String role,String rut,String phone,Boolean active){
  public UserRequest(String name,String email,String password,String role,String rut,String phone){this(name,email,password,role,rut,phone,null);}
 }
 public record UserView(Long id,String name,String email,String role,String rut,String phone,String authProvider,java.time.LocalDateTime createdAt,boolean active){}

 @Transactional(readOnly=true)
 public List<UserView> list(){return users.findAll().stream().map(this::view).toList();}

 @Transactional
 public UserView create(UserRequest request){
  if(request==null)throw new IllegalArgumentException("Los datos del usuario son obligatorios");
  validate(request,true);
  String email=normalize(request.email());
  if(users.findByEmail(email).isPresent())throw new IllegalArgumentException("El correo ya está registrado");
  User user=new User();apply(user,request,email);user.setPasswordHash(passwords.encode(request.password()));
  return view(users.save(user));
 }

 @Transactional
 public UserView update(Long id,UserRequest request){
  if(request==null)throw new IllegalArgumentException("Los datos del usuario son obligatorios");
  validate(request,false);
  User user=users.findById(id).orElseThrow(()->new NoSuchElementException("Usuario no encontrado"));
  String email=normalize(request.email());
  users.findByEmail(email).filter(existing->!existing.getId().equals(id))
   .ifPresent(existing->{throw new IllegalArgumentException("El correo ya está registrado");});
  preventSelfPrivilegeChange(user,request.role(),request.active());
  apply(user,request,email);
  if(request.password()!=null&&!request.password().isBlank())user.setPasswordHash(passwords.encode(request.password()));
  return view(users.save(user));
 }

 @Transactional
 public void delete(Long id){
  User user=users.findById(id).orElseThrow(()->new NoSuchElementException("Usuario no encontrado"));
  String currentEmail=currentEmail();
  if(currentEmail!=null&&user.getEmail().equalsIgnoreCase(currentEmail))throw new IllegalStateException("No puedes eliminar tu propia cuenta administradora");
  users.delete(user);
 }

 private void validate(UserRequest request,boolean creating){
  if(request.name()==null||request.name().isBlank()||request.email()==null||request.email().isBlank())
   throw new IllegalArgumentException("Nombre y correo son obligatorios");
  if(request.role()==null||!List.of("admin","customer").contains(request.role().toLowerCase(Locale.ROOT)))
   throw new IllegalArgumentException("El rol debe ser admin o customer");
  if(creating&&(request.password()==null||request.password().length()<8))
   throw new IllegalArgumentException("La contraseña inicial debe tener al menos 8 caracteres");
  if(request.password()!=null&&!request.password().isBlank()&&request.password().length()<8)
   throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
 }
 private void apply(User user,UserRequest request,String email){
  user.setName(request.name().trim());user.setEmail(email);user.setRole(request.role().toLowerCase(Locale.ROOT));
  user.setRut(request.rut());user.setPhone(request.phone());
  if(request.active()!=null)user.setEnabled(request.active());
 }
 private void preventSelfPrivilegeChange(User user,String role,Boolean active){
  String currentEmail=currentEmail();
  if(currentEmail!=null&&user.getEmail().equalsIgnoreCase(currentEmail)&&!"admin".equalsIgnoreCase(role))
   throw new IllegalStateException("No puedes quitarte el rol administrador");
  if(currentEmail!=null&&user.getEmail().equalsIgnoreCase(currentEmail)&&Boolean.FALSE.equals(active))
   throw new IllegalStateException("No puedes desactivar tu propia cuenta administradora");
 }
 private String currentEmail(){
  var authentication=SecurityContextHolder.getContext().getAuthentication();
  return authentication==null?null:authentication.getName();
 }
 private String normalize(String email){return email.trim().toLowerCase(Locale.ROOT);}
 private UserView view(User user){return new UserView(user.getId(),user.getName(),user.getEmail(),user.getRole(),user.getRut(),user.getPhone(),user.getAuthProvider(),user.getCreatedAt(),user.isEnabled());}
}
