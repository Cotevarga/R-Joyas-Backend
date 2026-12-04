package cl.rjoyas.controller;

import cl.rjoyas.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
 private final OrderService orders;
 public OrderController(OrderService orders){this.orders=orders;}

 @GetMapping("/orders/{receiptToken}/invoice")
 public OrderService.InvoiceView invoice(@PathVariable String receiptToken){return orders.getPublicInvoice(receiptToken);}

 @GetMapping("/admin/orders/{saleCode}/invoice")
 public OrderService.InvoiceView adminInvoice(@PathVariable String saleCode){return orders.getInvoice(saleCode);}

 @GetMapping("/admin/orders")
 public List<OrderService.AdminOrderView> adminOrders(@RequestParam(required=false) String status){return orders.listOrders(status);}

 @PatchMapping("/admin/orders/{saleCode}/cancel")
 public OrderService.AdminOrderView cancel(@PathVariable String saleCode){return orders.cancelPendingOrder(saleCode);}

 @PatchMapping("/admin/orders/{saleCode}/confirm-transfer")
 public OrderService.AdminOrderView confirmTransfer(@PathVariable String saleCode){return orders.confirmTransfer(saleCode);}

 @PatchMapping("/admin/orders/{saleCode}/confirm-manual-payment")
 public OrderService.AdminOrderView confirmManualPayment(@PathVariable String saleCode){return orders.confirmManualPayment(saleCode);}

 public record PaymentReviewRequest(String action,String note){}

 @PostMapping("/admin/pos/sales")
 public OrderService.AdminOrderView createPosSale(@RequestBody OrderService.PosSaleRequest request,Authentication authentication){
  return orders.createPosSale(request,authentication.getName());
 }

 @PatchMapping("/admin/orders/{saleCode}/payment-review")
 public OrderService.AdminOrderView reviewPayment(@PathVariable String saleCode,
                                                   @RequestBody PaymentReviewRequest request,
                                                   Authentication authentication){
  if(request==null||request.action()==null)throw new IllegalArgumentException("Indique la resolución del pago");
  return switch(request.action().toUpperCase(java.util.Locale.ROOT)){
   case "APPROVE"->orders.approveReviewedPayment(saleCode,authentication.getName(),request.note());
   case "REFUND"->orders.recordReviewedPaymentRefund(saleCode,authentication.getName(),request.note());
   default->throw new IllegalArgumentException("Resolución de pago no válida");
  };
 }
}
