package cl.rjoyas.security;
import io.jsonwebtoken.*; import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.io.IOException; import java.util.List;
@Component
public class JwtFilter extends jakarta.servlet.http.HttpFilter {
 @Value("${app.jwt.secret}") private String secret;
 @Override protected void doFilter(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
  String h=req.getHeader("Authorization");
  if(h!=null&&h.startsWith("Bearer ")){
   try{
    Claims c=Jwts.parser().verifyWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(secret.getBytes())).build().parseSignedClaims(h.substring(7)).getPayload();
    String role=c.get("role",String.class);
    var auth=new UsernamePasswordAuthenticationToken(c.getSubject(),null,List.of(new SimpleGrantedAuthority("ROLE_"+role.toUpperCase())));
    SecurityContextHolder.getContext().setAuthentication(auth);
   }catch(Exception ignored){SecurityContextHolder.clearContext();}
  }
  chain.doFilter(req,res);
 }
}
