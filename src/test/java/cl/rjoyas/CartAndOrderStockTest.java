package cl.rjoyas;

import cl.rjoyas.entity.Product;
import cl.rjoyas.controller.AdminReportsController;
import cl.rjoyas.repository.OrderRepository;
import cl.rjoyas.repository.ProductRepository;
import cl.rjoyas.repository.StockMovementRepository;
import cl.rjoyas.service.OrderService;
import cl.rjoyas.service.CreditNoteService;
import cl.rjoyas.service.AuthService;
import cl.rjoyas.service.PaymentProviderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartAndOrderStockTest {
 @Autowired ProductRepository products;
 @Autowired OrderRepository orders;
 @Autowired StockMovementRepository stockMovements;
 @Autowired OrderService orderService;
 @Autowired CreditNoteService creditNoteService;
 @Autowired AdminReportsController reports;
 @Autowired MockMvc mvc;
 @Autowired AuthService auth;
 @Autowired PaymentProviderService paymentProviders;

 @Test void shortSaleCodesRequirePrivateReceiptLinksAndPreserveLegacyLinks() throws Exception {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(5);products.saveAndFlush(product);
  var request=new OrderService.CreateFlowOrderRequest("Cliente","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),1)));
  var first=orderService.createFlowOrder(request);
  var second=orderService.createPosSale(new OrderService.PosSaleRequest(null,null,null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),1)),"CASH"),"admin@test");

  assertTrue(first.saleCode().matches("RJ-\\d{6,}"));
  assertTrue(second.saleCode().matches("RJ-\\d{6,}"));
  assertNotEquals(first.saleCode(),second.saleCode());
  assertTrue(first.receiptToken().matches("RC-[0-9A-F]{32}"));

  mvc.perform(get("/api/v1/orders/"+first.saleCode()+"/invoice")).andExpect(status().isNotFound());
  mvc.perform(get("/api/v1/orders/"+first.receiptToken()+"/invoice"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.saleCode").value(first.saleCode()));
  mvc.perform(get("/api/v1/admin/orders/"+first.saleCode()+"/invoice")).andExpect(status().isForbidden());
  String admin=(String)auth.login("mariajosevarga@gmail.com","test-maria-password").get("accessToken");
  mvc.perform(get("/api/v1/admin/orders/"+first.saleCode()+"/invoice").header("Authorization","Bearer "+admin))
   .andExpect(status().isOk()).andExpect(jsonPath("$.saleCode").value(first.saleCode()));

  var legacy=orders.findBySaleCode(first.saleCode()).orElseThrow();
  String legacyCode="RJ-4D7298D224474A51B402F594852CE132";
  legacy.setReceiptToken(null);legacy.setSaleCode(legacyCode);orders.saveAndFlush(legacy);
  mvc.perform(get("/api/v1/orders/"+legacyCode+"/invoice"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.saleCode").value(legacyCode));
 }

 @Test void mercadoPagoReturnRequiresThePrivateReceiptToken() throws Exception {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(2);products.saveAndFlush(product);
  var order=orderService.createPendingOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente","cliente@rjoyas.cl",null,null,List.of(new OrderService.OrderItemRequest(product.getId(),1))),"MERCADOPAGO");
  assertThrows(org.springframework.web.server.ResponseStatusException.class,
   ()->paymentProviders.validateMercadoPagoReceipt(order.saleCode(),null));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,
   ()->paymentProviders.validateMercadoPagoReceipt(order.saleCode(),"RC-INVALID"));
  mvc.perform(get("/api/v1/payments/mercadopago/return")
    .param("payment_id","123").param("external_reference",order.saleCode()).param("status","approved"))
   .andExpect(status().isUnauthorized());
  assertDoesNotThrow(()->paymentProviders.validateMercadoPagoReceipt(order.saleCode(),order.receiptToken()));
 }

 @Test void flowSandboxReturnsToThePrivateReceipt() throws Exception {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(2);products.saveAndFlush(product);
  var order=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente","cliente@rjoyas.cl",null,null,List.of(new OrderService.OrderItemRequest(product.getId(),1))));
  mvc.perform(get("/api/v1/payments/flow/return").param("token",order.flowToken()))
   .andExpect(status().isFound())
   .andExpect(header().string("Location","http://localhost:5173/comprobante/"+order.receiptToken()));
  mvc.perform(get("/api/v1/orders/"+order.receiptToken()+"/invoice"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.saleCode").value(order.saleCode()))
   .andExpect(jsonPath("$.status").value("pagada"));
 }

 @Test void flowReturnPreservesLegacyReceiptLinks() throws Exception {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(2);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente","cliente@rjoyas.cl",null,null,List.of(new OrderService.OrderItemRequest(product.getId(),1))));
  var order=orders.findBySaleCode(created.saleCode()).orElseThrow();
  String legacyCode="RJ-4D7298D224474A51B402F594852CE132";
  order.setReceiptToken(null);order.setSaleCode(legacyCode);orders.saveAndFlush(order);

  mvc.perform(get("/api/v1/payments/flow/return").param("token",created.flowToken()))
   .andExpect(status().isFound())
   .andExpect(header().string("Location","http://localhost:5173/comprobante/"+legacyCode));
  mvc.perform(get("/api/v1/orders/"+legacyCode+"/invoice"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("pagada"));
 }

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

 @Test void routesLatePaymentToManualReviewWhenStockWasSold() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(1);product.setDiscountPercent(0);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente Prueba","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),1))));

  product.setStock(0);products.saveAndFlush(product);
  var payment=orderService.confirmPayment(created.saleCode());
  assertEquals("PAGO_REVISAR",payment.status());
  assertEquals("PAGO_REVISAR",orders.findBySaleCode(created.saleCode()).orElseThrow().getStatus());
  assertEquals(0,products.findById(product.getId()).orElseThrow().getStock());
 }

 @Test void reservesStockAgainstOtherPendingOrders() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(3);products.saveAndFlush(product);
  var request=new OrderService.CreateFlowOrderRequest("Cliente","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),2)));
  orderService.createFlowOrder(request);
  assertThrows(IllegalStateException.class,()->orderService.createFlowOrder(request));
 }

 @Test void posSaleDeductsStockAndCreatesKardexEntryAtomically() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(3);product.setPrice(java.math.BigDecimal.valueOf(15990));products.saveAndFlush(product);
  var sale=orderService.createPosSale(new OrderService.PosSaleRequest(null,null,null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),2)),"CASH"),"admin@test");
  assertEquals("pagada",sale.status());
  assertEquals("Cliente mostrador",sale.buyerName());
  assertEquals(1,products.findById(product.getId()).orElseThrow().getStock());
  assertTrue(stockMovements.findAll().stream().anyMatch(movement ->
   sale.saleCode().equals(movement.getReferenceCode())&&movement.getQuantityChange()==-2));
 }

 @Test void latePaymentCanBeApprovedOnlyAfterStockBecomesAvailable() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(1);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente","cliente@rjoyas.cl",null,null,List.of(new OrderService.OrderItemRequest(product.getId(),1))));
  var order=orders.findBySaleCode(created.saleCode()).orElseThrow();
  order.setReservationExpiresAt(java.time.LocalDateTime.now().minusMinutes(1));orders.saveAndFlush(order);
  product.setStock(0);products.saveAndFlush(product);
  assertEquals("PAGO_REVISAR",orderService.confirmPayment(created.saleCode()).status());
  product.setStock(1);products.saveAndFlush(product);
  assertEquals("pagada",orderService.approveReviewedPayment(created.saleCode(),"admin@test","Stock repuesto").status());
  assertEquals(0,products.findById(product.getId()).orElseThrow().getStock());
 }

 @Test void expiresUnpaidReservationAndReleasesCapacity() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(1);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente","cliente@rjoyas.cl",null,null,List.of(new OrderService.OrderItemRequest(product.getId(),1))));
  var order=orders.findBySaleCode(created.saleCode()).orElseThrow();
  order.setReservationExpiresAt(java.time.LocalDateTime.now().minusMinutes(1));orders.saveAndFlush(order);
  assertEquals(1,orderService.expirePendingReservations());
  assertEquals("VENCIDA",orders.findBySaleCode(created.saleCode()).orElseThrow().getStatus());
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

 @Test void profitabilityUsesTheCostSnapshotCapturedWhenTheOrderWasCreated() {
  Product product=products.findBySku("A001").orElseThrow();
  product.setStock(3);product.setPrice(java.math.BigDecimal.valueOf(15990));product.setCostPrice(java.math.BigDecimal.valueOf(5000));
  product.setDiscountPercent(0);products.saveAndFlush(product);
  var created=orderService.createFlowOrder(new OrderService.CreateFlowOrderRequest(
   "Cliente Prueba","cliente@rjoyas.cl",null,null,
   List.of(new OrderService.OrderItemRequest(product.getId(),2))));
  orderService.confirmPayment(created.saleCode());
  product.setCostPrice(java.math.BigDecimal.valueOf(1000));products.saveAndFlush(product);

  var row=reports.profitability(null,null).products().stream().filter(item->item.sku().equals("A001")).findFirst().orElseThrow();
  assertEquals(2,row.unitsSold());
  assertEquals(0,java.math.BigDecimal.valueOf(31980).compareTo(row.incomeTotal()));
  assertEquals(0,java.math.BigDecimal.valueOf(10000).compareTo(row.costTotal()));
  assertEquals(0,java.math.BigDecimal.valueOf(21980).compareTo(row.netProfit()));
  assertFalse(row.costMissing());
 }
}
