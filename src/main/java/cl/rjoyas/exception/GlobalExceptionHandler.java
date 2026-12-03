package cl.rjoyas.exception;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.Instant; import java.util.*;
@RestControllerAdvice
public class GlobalExceptionHandler {
 record ErrorResponse(String error,int status,String message,String timestamp){}
 @ExceptionHandler(NoSuchElementException.class) ResponseEntity<ErrorResponse> notFound(NoSuchElementException e){return status(HttpStatus.NOT_FOUND,e.getMessage());}
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<ErrorResponse> badRequest(IllegalArgumentException e){return status(HttpStatus.BAD_REQUEST,e.getMessage());}
 @ExceptionHandler(IllegalStateException.class) ResponseEntity<ErrorResponse> conflict(IllegalStateException e){return status(HttpStatus.CONFLICT,e.getMessage());}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ErrorResponse> dataConflict(DataIntegrityViolationException e){return status(HttpStatus.CONFLICT,"El registro no se puede eliminar o guardar porque está relacionado con otros datos");}
 private ResponseEntity<ErrorResponse> status(HttpStatus s,String m){return ResponseEntity.status(s).body(new ErrorResponse(s.name(),s.value(),m,Instant.now().toString()));}
}
