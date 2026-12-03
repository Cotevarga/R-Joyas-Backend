package cl.rjoyas;

import cl.rjoyas.entity.Product;
import cl.rjoyas.repository.OrderRepository;
import cl.rjoyas.repository.ProductRepository;
import cl.rjoyas.service.OrderService;
import cl.rjoyas.service.CreditNoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CartAndOrderStockTest {
 @Autowired ProductRepository products;
 @Autowired OrderRepository orders;
 @Autowired OrderService orderService;
 @Autowired CreditNoteService creditNoteService;

 @Test void createsFlowOrderCalculatesTotalAndDeductsStockOnceAfterPayment() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(3);product.setPrice(java.math.BigDecimal.valueOf(15990));product.setDiscountPercent(0);
  products.saveAndFlush(product);

  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente Prueba","cliente@rjoyas.cl","+56912345678","Calle 123",
   List.of(new OrderService.OrderItemRequest(product.getId(),2))));

  assertNotNull(created.flowToken());
  assertEquals("pendiente_pago",created.status());
  assertEquals(java.math.BigDecimal.valueOf(31980),created.totalAmount());
  assertEquals(3,products.findById(product.getId()).orElseThrow().getStock());
  assertEquals("pagada",orderService.confirmPayment(created.saleCode()).status());
  assertEquals(1,products.findById(product.getId()).orElseThrow().getStock());

  orderService.confirmPayment(created.saleCode());
  assertEquals(1,products.findById(product.getId()).orElseThrow().getStock());
 }

 @Test void doesNotConfirmOrderWhenStockWasSoldBeforePayment() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(1);product.setDiscountPercent(0);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente Prueba","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),1))));

  product.setStock(0);products.saveAndFlush(product);
  assertThrows(IllegalStateException.class,()->orderService.confirmPayment(created.saleCode()));
  assertEquals("pendiente_pago",orders.findBySaleCode(created.saleCode()).orElseThrow().getStatus());
  assertEquals(0,products.findById(product.getId()).orElseThrow().getStock());
 }

 @Test void partialAndFullCreditNotesRestoreOnlyReturnedStock() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(3);product.setPrice(java.math.BigDecimal.valueOf(15990));product.setDiscountPercent(0);
  products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente Prueba","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),2))));
  orderService.confirmPayment(created.saleCode());
  var order=orders.findBySaleCode(created.saleCode()).orElseThrow();
  Long orderItemId=order.getItems().get(0).getId();

  var partial=creditNoteService.issue(created.saleCode(),new CreditNoteService.IssueRequest(
   "Cambio de producto",List.of(new CreditNoteService.ReturnLineRequest(orderItemId,1))));
  assertEquals(java.math.BigDecimal.valueOf(15990),partial.amount());
  assertEquals(2,products.findById(product.getId()).orElseThrow().getStock());
  assertEquals("pagada",orders.findBySaleCode(created.saleCode()).orElseThrow().getStatus());

  var complete=creditNoteService.issue(created.saleCode(),new CreditNoteService.IssueRequest(
   "Devolución completa",List.of(new CreditNoteService.ReturnLineRequest(orderItemId,1))));
  assertEquals(java.math.BigDecimal.valueOf(15990),complete.amount());
  assertEquals(3,products.findById(product.getId()).orElseThrow().getStock());
  assertEquals("DEVUELTA_NC",orders.findBySaleCode(created.saleCode()).orElseThrow().getStatus());
 }
}
