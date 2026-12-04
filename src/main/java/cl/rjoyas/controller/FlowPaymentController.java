package cl.rjoyas.controller;

import cl.rjoyas.service.FlowPaymentService;
import cl.rjoyas.service.PaymentMethodsService;
import cl.rjoyas.service.OrderService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/flow")
public class FlowPaymentController {
 private final FlowPaymentService flow;
 private final PaymentMethodsService methods;
 @Value("${app.frontend.base-url:http://localhost:5173}") private String frontendBaseUrl;
 public FlowPaymentController(FlowPaymentService flow,PaymentMethodsService methods){this.flow=flow;this.methods=methods;}

 @PostMapping("/create")
 public FlowPaymentService.PaymentStart create(@RequestBody OrderService.CreateFlowOrderRequest request){
  if(!methods.isFlowEnabled())throw new IllegalStateException("Flow no está habilitado o configurado");
  return flow.createPayment(request);
 }

 @PostMapping("/confirm")
 public ResponseEntity<Void> confirm(@RequestParam("token") String token){
  flow.confirmToken(token);
  return ResponseEntity.ok().build();
 }

 @GetMapping("/return")
 public ResponseEntity<Void> paymentReturn(@RequestParam("token") String token){
  var result=flow.confirmToken(token);
  String receipt=result.receiptToken()==null?result.saleCode():result.receiptToken();
  return ResponseEntity.status(302).header(HttpHeaders.LOCATION,
   frontendBaseUrl+"/comprobante/"+receipt).build();
 }
}
