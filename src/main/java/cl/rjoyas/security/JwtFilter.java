package cl.rjoyas.security;
import io.jsonwebtoken.*; import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import cl.rjoyas.entity.User;
import cl.rjoyas.repository.UserRepository;
import java.io.IOException; import java.util.List;
@Component
public class JwtFilter extends jakarta.servlet.http.HttpFilter {
 private final UserRepository users;
 @Value("${app.jwt.secret}") private String secret;
 public JwtFilter(UserRepository users){this.users=users;}
 @Override protected void doFilter(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
  String h=req.getHeader("Authorization");
  if(h!=null&&h.startsWith("Bearer ")){
   Claims claims=null;
   try{
    claims=Jwts.parser().verifyWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(secret.getBytes())).build().parseSignedClaims(h.substring(7)).getPayload();
   }catch(JwtException|IllegalArgumentException ex){SecurityContextHolder.clearContext();}
   if(claims!=null){
    User user=users.findByEmail(claims.getSubject()).filter(User::isEnabled).orElse(null);
    if(user==null){SecurityContextHolder.clearContext();}
    else{
     var auth=new UsernamePasswordAuthenticationToken(user.getEmail(),null,List.of(new SimpleGrantedAuthority("ROLE_"+user.getRole().toUpperCase())));
     SecurityContextHolder.getContext().setAuthentication(auth);
    }
   }
  }
  chain.doFilter(req,res);
 }
}
