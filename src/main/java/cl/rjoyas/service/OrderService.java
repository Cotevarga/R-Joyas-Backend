package cl.rjoyas.service;

import cl.rjoyas.entity.*;
import cl.rjoyas.repository.OrderRepository;
import cl.rjoyas.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.math.RoundingMode;

@Service
public class OrderService {
 private final ProductRepository products;
 private final OrderRepository orders;
 private final LogisticsConfigService logistics;
 public OrderService(ProductRepository products,OrderRepository orders,LogisticsConfigService logistics){this.products=products;this.orders=orders;this.logistics=logistics;}

 public record OrderItemRequest(Long productId,Integer quantity,String selectedSize,String engravingText){
  public OrderItemRequest(Long productId,Integer quantity){this(productId,quantity,null,null);}
 }
 public record CreateFlowOrderRequest(String buyerName,String buyerEmail,String buyerPhone,String shippingAddress,
                                      String buyerRut,String region,String commune,String deliveryMethod,
                                      BigDecimal shippingCost,List<OrderItemRequest> items){
  public CreateFlowOrderRequest(String buyerName,String buyerEmail,String buyerPhone,String shippingAddress,List<OrderItemRequest> items){
   this(buyerName,buyerEmail,buyerPhone,shippingAddress,null,null,null,"RETIRO",BigDecimal.ZERO,items);
  }
 }
 public record FlowOrderResult(String saleCode,String flowToken,BigDecimal totalAmount,String status){}
 public record InvoiceLine(Long id,String sku,String title,String size,String engraving,Integer quantity,BigDecimal unitPrice,
                           Integer discountPercent,BigDecimal subtotal){}
 public record InvoiceView(String saleCode,String flowOrder,String paymentMethod,String status,
                           java.time.LocalDateTime createdAt,java.time.LocalDateTime paidAt,
                           String buyerName,String buyerRut,String buyerEmail,String buyerPhone,String shippingAddress,
                           String commune,String region,String deliveryMethod,List<InvoiceLine> items,
                           BigDecimal netAmount,BigDecimal taxAmount,BigDecimal shippingCost,BigDecimal totalAmount,
                           boolean vatEnabled,BigDecimal vatRatePercent){}
 public record AdminOrderView(String saleCode,String buyerName,String buyerEmail,String status,
                              java.time.LocalDateTime createdAt,BigDecimal totalAmount,String paymentMethod){}

 @Transactional
 public FlowOrderResult createFlowOrder(CreateFlowOrderRequest request){
  return createPendingOrder(request,"FLOW");
 }

 @Transactional
 public FlowOrderResult createPendingOrder(CreateFlowOrderRequest request,String paymentMethod){
  if(request.items()==null||request.items().isEmpty())throw new IllegalArgumentException("La orden debe incluir productos");
  if(paymentMethod==null||!List.of("FLOW","WEBPAY","MERCADOPAGO","BANK_TRANSFER","WHATSAPP").contains(paymentMethod))
   throw new IllegalArgumentException("Método de pago no válido");
  PurchaseOrder order=new PurchaseOrder();
  order.setSaleCode("RJ-"+UUID.randomUUID().toString().replace("-","").toUpperCase());
  order.setFlowToken(UUID.randomUUID().toString());
  order.setPaymentMethod(paymentMethod);
  order.setBuyerName(request.buyerName());order.setBuyerEmail(request.buyerEmail());
  order.setBuyerPhone(request.buyerPhone());order.setShippingAddress(request.shippingAddress());order.setBuyerRut(request.buyerRut());
  order.setRegion(request.region());order.setCommune(request.commune());
  String deliveryMethod=request.deliveryMethod()==null?"RETIRO":request.deliveryMethod().toUpperCase(java.util.Locale.ROOT);
  BigDecimal shipping=logistics.quoteShipping(request.region(),request.commune(),deliveryMethod);
  var logisticsSettings=logistics.current();
  order.setDeliveryMethod(deliveryMethod);order.setShippingCost(shipping);
  Map<Long,Integer> requestedStock=new HashMap<>();
  for(OrderItemRequest requested:request.items()){
   if(requested.productId()==null)throw new IllegalArgumentException("Producto inválido");
   if(requested.quantity()==null||requested.quantity()<1)throw new IllegalArgumentException("Cantidad inválida");
   requestedStock.merge(requested.productId(),requested.quantity(),Integer::sum);
  }
  for(var entry:requestedStock.entrySet()){
   Product product=products.findByIdForUpdate(entry.getKey()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   if(product.getStock()==null||product.getStock()<entry.getValue())throw new IllegalStateException("Stock insuficiente para "+product.getSku());
  }
  BigDecimal total=BigDecimal.ZERO;
  for(OrderItemRequest requested:request.items()){
   Product product=products.findByIdForUpdate(requested.productId()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   BigDecimal unitPrice=product.getPrice();
   BigDecimal payableUnitPrice=unitPrice;
   if(product.getDiscountPercent()!=null&&product.getDiscountPercent()>0){
    payableUnitPrice=unitPrice.multiply(BigDecimal.valueOf(100L-product.getDiscountPercent())).divide(BigDecimal.valueOf(100),0,RoundingMode.HALF_UP);
   }
   OrderLine line=new OrderLine();line.setProduct(product);line.setProductTitle(product.getTitle());line.setProductSku(product.getSku());
   line.setQuantity(requested.quantity());line.setUnitPrice(unitPrice);line.setDiscountPercent(product.getDiscountPercent()==null?0:product.getDiscountPercent());
   line.setSelectedSize(requested.selectedSize());line.setEngravingText(requested.engravingText());
   line.setSubtotal(payableUnitPrice.multiply(BigDecimal.valueOf(requested.quantity())));
   order.addItem(line);total=total.add(line.getSubtotal());
  }
  BigDecimal payable=total.add(shipping);
  BigDecimal net=logisticsSettings.isVatEnabled()
   ?payable.multiply(new BigDecimal("100")).divide(new BigDecimal("100").add(logisticsSettings.getVatRatePercent()),0,RoundingMode.HALF_UP)
   :payable;
  order.setNetAmount(net);order.setTaxAmount(payable.subtract(net));order.setTotalAmount(payable);
  order.setVatEnabled(logisticsSettings.isVatEnabled());order.setVatRatePercent(logisticsSettings.getVatRatePercent());
  order=orders.save(order);
  return new FlowOrderResult(order.getSaleCode(),order.getFlowToken(),order.getTotalAmount(),order.getStatus());
 }

 @Transactional
 public FlowOrderResult confirmPayment(String saleCode){
  return confirmPayment(saleCode,null);
 }

 @Transactional
 public FlowOrderResult confirmPayment(String saleCode,String flowOrder){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if("pagada".equals(order.getStatus()))return result(order);
  if(!"pendiente_pago".equals(order.getStatus()))throw new IllegalStateException("La orden no está pendiente de pago");
  for(OrderLine line:order.getItems()){
   Product product=products.findByIdForUpdate(line.getProduct().getId()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   if(product.getStock()==null||product.getStock()<line.getQuantity())throw new IllegalStateException("Stock insuficiente para "+product.getSku());
   product.setStock(product.getStock()-line.getQuantity());
   product.setStatus(product.getStock()>0?"Activo":"Agotado");
   products.save(product);
  }
  order.setStatus("pagada");
  order.setFlowOrder(flowOrder);
  order.setPaidAt(java.time.LocalDateTime.now());
  return result(orders.save(order));
 }

 @Transactional
 public PurchaseOrder updateFlowToken(String saleCode,String flowToken){
  PurchaseOrder order=orders.findBySaleCode(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  order.setFlowToken(flowToken);
  return orders.save(order);
 }

 @Transactional(readOnly=true)
 public PurchaseOrder findByFlowToken(String flowToken){
  return orders.findByFlowToken(flowToken).orElseThrow(()->new NoSuchElementException("Orden de pago no encontrada"));
 }

 @Transactional(readOnly=true)
 public InvoiceView getInvoice(String saleCode){
  PurchaseOrder order=orders.findBySaleCode(saleCode).orElseThrow(()->new NoSuchElementException("Comprobante no encontrado"));
  List<InvoiceLine> lines=order.getItems().stream().map(line->new InvoiceLine(line.getId(),line.getProductSku(),line.getProductTitle(),
   line.getSelectedSize(),line.getEngravingText(),line.getQuantity(),line.getUnitPrice(),line.getDiscountPercent(),line.getSubtotal())).toList();
  return new InvoiceView(order.getSaleCode(),order.getFlowOrder(),order.getPaymentMethod(),order.getStatus(),order.getCreatedAt(),
   order.getPaidAt(),order.getBuyerName(),order.getBuyerRut(),order.getBuyerEmail(),order.getBuyerPhone(),
   order.getShippingAddress(),order.getCommune(),order.getRegion(),order.getDeliveryMethod(),lines,
   order.getNetAmount(),order.getTaxAmount(),order.getShippingCost(),order.getTotalAmount(),order.isVatEnabled(),order.getVatRatePercent());
 }

 @Transactional(readOnly=true)
 public List<AdminOrderView> listOrders(String status){
  return orders.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,"createdAt"))
   .stream().filter(order->status==null||status.isBlank()||order.getStatus().equalsIgnoreCase(status))
   .map(order->new AdminOrderView(order.getSaleCode(),order.getBuyerName(),order.getBuyerEmail(),order.getStatus(),order.getCreatedAt(),order.getTotalAmount(),order.getPaymentMethod())).toList();
 }

 @Transactional
 public AdminOrderView cancelPendingOrder(String saleCode){
  PurchaseOrder order=orders.findBySaleCode(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!"pendiente_pago".equals(order.getStatus()))throw new IllegalStateException("Solo se pueden cancelar órdenes pendientes de pago");
  order.setStatus("CANCELADA");orders.save(order);
  return new AdminOrderView(order.getSaleCode(),order.getBuyerName(),order.getBuyerEmail(),order.getStatus(),order.getCreatedAt(),order.getTotalAmount(),order.getPaymentMethod());
 }

 @Transactional
 public AdminOrderView confirmTransfer(String saleCode){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!"BANK_TRANSFER".equals(order.getPaymentMethod()))throw new IllegalStateException("La venta no corresponde a una transferencia");
  return confirmManualPayment(saleCode);
 }

 @Transactional
 public AdminOrderView confirmManualPayment(String saleCode){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!List.of("BANK_TRANSFER","WHATSAPP").contains(order.getPaymentMethod()))
   throw new IllegalStateException("La venta no corresponde a un pago manual");
  FlowOrderResult confirmed=confirmPayment(saleCode,"MANUAL-"+order.getPaymentMethod());
  return new AdminOrderView(confirmed.saleCode(),order.getBuyerName(),order.getBuyerEmail(),confirmed.status(),order.getCreatedAt(),confirmed.totalAmount(),order.getPaymentMethod());
 }

 @Transactional(readOnly=true)
 public PurchaseOrder getOrder(String saleCode){
  return orders.findBySaleCode(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
 }

 private FlowOrderResult result(PurchaseOrder order){return new FlowOrderResult(order.getSaleCode(),order.getFlowToken(),order.getTotalAmount(),order.getStatus());}
}
