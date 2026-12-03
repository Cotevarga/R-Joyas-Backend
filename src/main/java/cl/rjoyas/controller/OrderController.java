package cl.rjoyas.controller;

import cl.rjoyas.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class OrderController {
 private final OrderService orders;
 public OrderController(OrderService orders){this.orders=orders;}

 @GetMapping("/orders/{saleCode}/invoice")
 public OrderService.InvoiceView invoice(@PathVariable String saleCode){return orders.getInvoice(saleCode);}

 @GetMapping("/admin/orders")
 public List<OrderService.AdminOrderView> adminOrders(@RequestParam(required=false) String status){return orders.listOrders(status);}

 @PatchMapping("/admin/orders/{saleCode}/cancel")
 public OrderService.AdminOrderView cancel(@PathVariable String saleCode){return orders.cancelPendingOrder(saleCode);}
}
