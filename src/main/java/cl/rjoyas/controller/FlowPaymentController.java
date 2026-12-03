package cl.rjoyas.controller;

import cl.rjoyas.service.FlowPaymentService;
import cl.rjoyas.service.OrderService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/flow")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class FlowPaymentController {
 private final FlowPaymentService flow;
 @Value("${app.frontend.base-url:http://localhost:5173}") private String frontendBaseUrl;
 public FlowPaymentController(FlowPaymentService flow){this.flow=flow;}

 @PostMapping("/create")
 public FlowPaymentService.PaymentStart create(@RequestBody OrderService.CreateFlowOrderRequest request){return flow.createPayment(request);}

 @PostMapping("/confirm")
 public ResponseEntity<Void> confirm(@RequestParam("token") String token){
  flow.confirmToken(token);
  return ResponseEntity.ok().build();
 }

 @GetMapping("/return")
 public ResponseEntity<Void> paymentReturn(@RequestParam("token") String token){
  var result=flow.confirmToken(token);
  return ResponseEntity.status(302).header(HttpHeaders.LOCATION,
   frontendBaseUrl+"/comprobante/"+result.saleCode()).build();
 }
}
