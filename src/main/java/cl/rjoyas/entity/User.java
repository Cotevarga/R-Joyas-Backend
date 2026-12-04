package cl.rjoyas.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(unique=true,nullable=false) private String email;
 @Column(name="password_hash") private String passwordHash;
 private String rut,phone,address,region,commune;
 @Column(nullable=false) private String role="customer";
 @Column(nullable=false,columnDefinition="boolean default true") private boolean enabled=true;
 @Column(name="auth_provider") private String authProvider="local";
 @Column(name="created_at") @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;} public String getEmail(){return email;} public void setEmail(String v){email=v;}
 public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){passwordHash=v;} public String getRut(){return rut;} public void setRut(String v){rut=v;}
 public String getPhone(){return phone;} public void setPhone(String v){phone=v;} public String getAddress(){return address;} public void setAddress(String v){address=v;}
 public String getRegion(){return region;} public void setRegion(String v){region=v;} public String getCommune(){return commune;} public void setCommune(String v){commune=v;}
 public String getRole(){return role;} public void setRole(String v){role=v;} public String getAuthProvider(){return authProvider;} public void setAuthProvider(String v){authProvider=v;}
 public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
