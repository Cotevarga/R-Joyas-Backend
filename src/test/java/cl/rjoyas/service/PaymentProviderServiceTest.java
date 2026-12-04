package cl.rjoyas.service;

import cl.rjoyas.entity.PurchaseOrder;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PaymentProviderServiceTest {
 @Test void mercadoPagoCheckoutIncludesPrivateReceiptInSuccessReturn() {
  OrderService orders=mock(OrderService.class);
  PaymentMethodsService methods=mock(PaymentMethodsService.class);
  RestClient.Builder builder=RestClient.builder();
  MockRestServiceServer server=MockRestServiceServer.bindTo(builder).build();
  PaymentProviderService provider=new PaymentProviderService(orders,methods,builder);
  org.springframework.test.util.ReflectionTestUtils.setField(provider,"backendBaseUrl","https://backend.example");
  org.springframework.test.util.ReflectionTestUtils.setField(provider,"mercadoPagoEnvironment","TEST");

  var request=new OrderService.CreateFlowOrderRequest("Cliente","cliente@example.cl",null,null,List.of());
  var created=new OrderService.FlowOrderResult("RJ-000123","flow-token",BigDecimal.ZERO,"pendiente_pago","RC-PRIVATE");
  PurchaseOrder saved=mock(PurchaseOrder.class);
  when(methods.isMercadoPagoEnabled()).thenReturn(true);
  when(methods.mercadoPagoAccessToken()).thenReturn("test-token");
  when(orders.createPendingOrder(request,"MERCADOPAGO")).thenReturn(created);
  when(orders.getOrder(created.saleCode())).thenReturn(saved);
  when(saved.getItems()).thenReturn(List.of());
  when(saved.getTotalAmount()).thenReturn(BigDecimal.ZERO);
  when(saved.getBuyerEmail()).thenReturn("cliente@example.cl");
  server.expect(requestTo("https://api.mercadopago.com/checkout/preferences"))
   .andExpect(jsonPath("$.external_reference").value("RJ-000123"))
   .andExpect(jsonPath("$.back_urls.success").value("https://backend.example/api/v1/payments/mercadopago/return?receipt=RC-PRIVATE"))
   .andRespond(withSuccess("{\"id\":\"preference\",\"sandbox_init_point\":\"https://payment.example\"}",MediaType.APPLICATION_JSON));

  var checkout=provider.createMercadoPago(request);

  assertEquals("RJ-000123",checkout.saleCode());
  assertEquals("RC-PRIVATE",checkout.receiptToken());
  server.verify();
 }

 @Test void mercadoPagoReturnConfirmsPaymentAndUsesPrivateReceipt() {
  OrderService orders=mock(OrderService.class);
  PaymentMethodsService methods=mock(PaymentMethodsService.class);
  RestClient.Builder builder=RestClient.builder();
  MockRestServiceServer server=MockRestServiceServer.bindTo(builder).build();
  PaymentProviderService provider=new PaymentProviderService(orders,methods,builder);
  org.springframework.test.util.ReflectionTestUtils.setField(provider,"frontendBaseUrl","https://store.example");
  PurchaseOrder order=mock(PurchaseOrder.class);
  when(methods.isMercadoPagoConfigured()).thenReturn(true);
  when(methods.mercadoPagoAccessToken()).thenReturn("test-token");
  when(orders.getOrder("RJ-000123")).thenReturn(order);
  when(order.getPaymentMethod()).thenReturn("MERCADOPAGO");
  when(order.getStatus()).thenReturn("pendiente_pago");
  when(order.getTotalAmount()).thenReturn(BigDecimal.valueOf(4900));
  when(order.getReceiptToken()).thenReturn("RC-PRIVATE");
  when(orders.confirmPayment("RJ-000123","123"))
   .thenReturn(new OrderService.FlowOrderResult("RJ-000123","flow-token",BigDecimal.valueOf(4900),"pagada","RC-PRIVATE"));
  server.expect(requestTo("https://api.mercadopago.com/v1/payments/123"))
   .andRespond(withSuccess("{\"external_reference\":\"RJ-000123\",\"status\":\"approved\",\"transaction_amount\":4900}",MediaType.APPLICATION_JSON));

  provider.validateMercadoPagoReceipt("RJ-000123","RC-PRIVATE");
  String saleCode=provider.completeMercadoPago("123","RJ-000123");
  assertEquals("https://store.example/comprobante/RC-PRIVATE",provider.frontendReceiptUrl(saleCode));
  server.verify();
 }
}
