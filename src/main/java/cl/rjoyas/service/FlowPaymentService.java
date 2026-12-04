package cl.rjoyas.service;

import cl.rjoyas.entity.PurchaseOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

@Service
public class FlowPaymentService {
 private final OrderService orders;
 private final PaymentSettingsService settings;
 private final RestClient restClient;
 @Value("${app.backend.base-url:http://localhost:8080}") private String backendBaseUrl;

 public FlowPaymentService(OrderService orders,PaymentSettingsService settings,RestClient.Builder builder){
  this.orders=orders;this.settings=settings;this.restClient=builder.build();
 }

 public record PaymentStart(String saleCode,String flowToken,BigDecimal totalAmount,String redirectUrl,boolean demoMode,String receiptToken){}
 public record FlowCreateResponse(String url,String token,String flowOrder){}
 public record FlowStatusResponse(String token,String commerceOrder,Integer flowOrder,Integer status){}

 public PaymentStart createPayment(OrderService.CreateFlowOrderRequest request){
  var order=orders.createFlowOrder(request);
  var credentials=settings.resolveCredentials();
  if(!credentials.configured()){
   if(!"SANDBOX".equalsIgnoreCase(credentials.environment()))
    throw new IllegalStateException("Flow production credentials are not configured");
   return new PaymentStart(order.saleCode(),order.flowToken(),order.totalAmount(),null,true,order.receiptToken());
  }
  Map<String,String> params=new TreeMap<>();
  params.put("apiKey",credentials.apiKey());
  params.put("commerceOrder",order.saleCode());
  params.put("subject","Compra R Joyas "+order.saleCode());
  params.put("currency","CLP");
  params.put("amount",order.totalAmount().stripTrailingZeros().toPlainString());
  params.put("email",request.buyerEmail());
  params.put("urlConfirmation",backendBaseUrl+"/api/v1/payments/flow/confirm");
  params.put("urlReturn",backendBaseUrl+"/api/v1/payments/flow/return");
  params.put("s",sign(params,credentials.secretKey()));
  MultiValueMap<String,String> form=new LinkedMultiValueMap<>();
  params.forEach(form::add);
  FlowCreateResponse response=restClient.post().uri(credentials.baseUrl()+"/payment/create")
   .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(FlowCreateResponse.class);
  if(response==null||response.token()==null||response.token().isBlank()||response.url()==null||response.url().isBlank())
   throw new IllegalStateException("Flow returned an incomplete payment session");
  orders.updateFlowToken(order.saleCode(),response.token());
  return new PaymentStart(order.saleCode(),response.token(),order.totalAmount(),response.url()+"?token="+response.token(),false,order.receiptToken());
 }

 public OrderService.FlowOrderResult confirmToken(String flowToken){
  if(flowToken==null||flowToken.isBlank())throw new IllegalArgumentException("Flow token is required");
  var credentials=settings.resolveCredentials();
  if(!credentials.configured()){
   if(!"SANDBOX".equalsIgnoreCase(credentials.environment()))
    throw new IllegalStateException("Flow production credentials are not configured");
   PurchaseOrder order=orders.findByFlowToken(flowToken);
   return orders.confirmPayment(order.getSaleCode(),"SANDBOX-"+order.getSaleCode());
  }
  Map<String,String> params=new TreeMap<>();
  params.put("apiKey",credentials.apiKey());params.put("token",flowToken);
  params.put("s",sign(params,credentials.secretKey()));
  var statusUri=org.springframework.web.util.UriComponentsBuilder.fromUriString(credentials.baseUrl()+"/payment/getStatus")
   .queryParam("apiKey",credentials.apiKey()).queryParam("token",flowToken).queryParam("s",params.get("s")).build().toUri();
  FlowStatusResponse status=restClient.get().uri(statusUri).retrieve().body(FlowStatusResponse.class);
  if(status==null||status.status()==null)throw new IllegalStateException("Flow returned an invalid payment status");
  PurchaseOrder paymentOrder=orders.findByFlowToken(flowToken);
  if(!paymentOrder.getSaleCode().equals(status.commerceOrder()))throw new IllegalStateException("Flow payment order does not match");
  if(status.status()!=2){
   throw new IllegalStateException("Flow payment is not approved (status "+status.status()+")");
  }
  if(status.commerceOrder()==null||status.commerceOrder().isBlank())
   throw new IllegalStateException("Flow response has no commerce order");
  return orders.confirmPayment(status.commerceOrder(),status.flowOrder()==null?null:String.valueOf(status.flowOrder()));
 }

 static String sign(Map<String,String> parameters,String secretKey){
  try{
   String canonical=new TreeMap<>(parameters).entrySet().stream()
    .filter(entry->!"s".equals(entry.getKey()))
    .map(entry->entry.getKey()+entry.getValue()).reduce("",String::concat);
   Mac mac=Mac.getInstance("HmacSHA256");
   mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
   return HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
  }catch(Exception ex){throw new IllegalStateException("Could not sign Flow request",ex);}
 }
}
