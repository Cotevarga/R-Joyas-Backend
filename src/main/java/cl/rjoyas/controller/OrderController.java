package cl.rjoyas.controller;

import cl.rjoyas.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
 private final OrderService orders;
 public OrderController(OrderService orders){this.orders=orders;}

 @GetMapping("/orders/{saleCode}/invoice")
 public OrderService.InvoiceView invoice(@PathVariable String saleCode){return orders.getInvoice(saleCode);}

 @GetMapping("/admin/orders")
 public List<OrderService.AdminOrderView> adminOrders(@RequestParam(required=false) String status){return orders.listOrders(status);}

 @PatchMapping("/admin/orders/{saleCode}/cancel")
 public OrderService.AdminOrderView cancel(@PathVariable String saleCode){return orders.cancelPendingOrder(saleCode);}

 @PatchMapping("/admin/orders/{saleCode}/confirm-transfer")
 public OrderService.AdminOrderView confirmTransfer(@PathVariable String saleCode){return orders.confirmTransfer(saleCode);}

 @PatchMapping("/admin/orders/{saleCode}/confirm-manual-payment")
 public OrderService.AdminOrderView confirmManualPayment(@PathVariable String saleCode){return orders.confirmManualPayment(saleCode);}
}
