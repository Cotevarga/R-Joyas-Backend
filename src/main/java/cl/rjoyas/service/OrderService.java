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
import java.util.TreeMap;
import java.util.LinkedHashMap;
import java.math.RoundingMode;

@Service
public class OrderService {
 private final ProductRepository products;
 private final OrderRepository orders;
 private final LogisticsConfigService logistics;
 private final StockMovementService stockMovements;
 public OrderService(ProductRepository products,OrderRepository orders,LogisticsConfigService logistics,
                     StockMovementService stockMovements){
  this.products=products;this.orders=orders;this.logistics=logistics;this.stockMovements=stockMovements;
 }
 private static final int RESERVATION_MINUTES=15;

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
 public record FlowOrderResult(String saleCode,String flowToken,BigDecimal totalAmount,String status,String receiptToken){}
 public record InvoiceLine(Long id,String sku,String title,String size,String engraving,Integer quantity,BigDecimal unitPrice,
                           Integer discountPercent,BigDecimal subtotal){}
 public record InvoiceView(String saleCode,String flowOrder,String paymentMethod,String status,
                           @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") java.time.LocalDateTime createdAt,
                           @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") java.time.LocalDateTime paidAt,
                           String buyerName,String buyerRut,String buyerEmail,String buyerPhone,String shippingAddress,
                           String commune,String region,String deliveryMethod,List<InvoiceLine> items,
                           BigDecimal netAmount,BigDecimal taxAmount,BigDecimal shippingCost,BigDecimal totalAmount,
                           boolean vatEnabled,BigDecimal vatRatePercent){}
 public record AdminOrderView(String saleCode,String buyerName,String buyerEmail,String status,
                              @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") java.time.LocalDateTime createdAt,
                              BigDecimal totalAmount,String paymentMethod,String buyerPhone,BigDecimal netAmount,
                              BigDecimal taxAmount,BigDecimal shippingCost,boolean vatEnabled,BigDecimal vatRatePercent,
                              @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") java.time.LocalDateTime reservationExpiresAt,
                              String paymentReviewNote){}
 public record PosSaleRequest(String buyerName,String buyerEmail,String buyerPhone,String buyerRut,
                              List<OrderItemRequest> items,String paymentMethod){}

 @Transactional
 public FlowOrderResult createFlowOrder(CreateFlowOrderRequest request){
  return createPendingOrder(request,"FLOW");
 }

 @Transactional
 public FlowOrderResult createPendingOrder(CreateFlowOrderRequest request,String paymentMethod){
  if(request.items()==null||request.items().isEmpty())throw new IllegalArgumentException("La orden debe incluir productos");
  if(paymentMethod==null||!List.of("FLOW","WEBPAY","MERCADOPAGO","BANK_TRANSFER","WHATSAPP","CASH").contains(paymentMethod))
   throw new IllegalArgumentException("Método de pago no válido");
  java.time.LocalDateTime now=java.time.LocalDateTime.now();
  PurchaseOrder order=new PurchaseOrder();
  order.setSaleCode("RJ-"+UUID.randomUUID().toString().replace("-","").toUpperCase());
  order.setReceiptToken("RC-"+UUID.randomUUID().toString().replace("-","").toUpperCase(java.util.Locale.ROOT));
  order.setFlowToken(UUID.randomUUID().toString());
  order.setPaymentMethod(paymentMethod);
  order.setBuyerName(request.buyerName());order.setBuyerEmail(request.buyerEmail());
  order.setBuyerPhone(request.buyerPhone());order.setShippingAddress(request.shippingAddress());order.setBuyerRut(request.buyerRut());
  order.setRegion(request.region());order.setCommune(request.commune());
  String deliveryMethod=request.deliveryMethod()==null?"RETIRO":request.deliveryMethod().toUpperCase(java.util.Locale.ROOT);
  BigDecimal shipping=logistics.quoteShipping(request.region(),request.commune(),deliveryMethod);
  var logisticsSettings=logistics.current();
  order.setDeliveryMethod(deliveryMethod);order.setShippingCost(shipping);
  Map<Long,Integer> requestedStock=new TreeMap<>();
  for(OrderItemRequest requested:request.items()){
   if(requested.productId()==null)throw new IllegalArgumentException("Producto inválido");
   if(requested.quantity()==null||requested.quantity()<1)throw new IllegalArgumentException("Cantidad inválida");
   requestedStock.merge(requested.productId(),requested.quantity(),Math::addExact);
  }
  Map<Long,Product> lockedProducts=new LinkedHashMap<>();
  for(var entry:requestedStock.entrySet()){
   Product product=products.findByIdForUpdate(entry.getKey()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   long reserved=orders.reservedQuantity(product.getId(),now);
   if(product.getStock()==null||product.getStock()-reserved<entry.getValue())
    throw new IllegalStateException("Stock insuficiente para "+product.getSku()+"; hay unidades reservadas en otras órdenes");
   lockedProducts.put(product.getId(),product);
  }
  BigDecimal total=BigDecimal.ZERO;
  for(OrderItemRequest requested:request.items()){
   Product product=lockedProducts.get(requested.productId());
   BigDecimal unitPrice=product.getPrice();
   BigDecimal payableUnitPrice=unitPrice;
   if(product.getDiscountPercent()!=null&&product.getDiscountPercent()>0){
    payableUnitPrice=unitPrice.multiply(BigDecimal.valueOf(100L-product.getDiscountPercent())).divide(BigDecimal.valueOf(100),0,RoundingMode.HALF_UP);
   }
   OrderLine line=new OrderLine();line.setProduct(product);line.setProductTitle(product.getTitle());line.setProductSku(product.getSku());
   line.setQuantity(requested.quantity());line.setUnitPrice(unitPrice);line.setDiscountPercent(product.getDiscountPercent()==null?0:product.getDiscountPercent());
   line.setUnitCost(product.getCostPrice());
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
  order.setReservationExpiresAt(now.plusMinutes(RESERVATION_MINUTES));
  order=orders.save(order);
  String saleCode=String.format(java.util.Locale.ROOT,"RJ-%06d",order.getId());
  if(orders.findBySaleCode(saleCode).isPresent())throw new IllegalStateException("El código de venta ya existe: "+saleCode);
  order.setSaleCode(saleCode);
  return result(orders.saveAndFlush(order));
 }

 @Transactional
 public FlowOrderResult confirmPayment(String saleCode){
  return confirmPayment(saleCode,null);
 }

 @Transactional
 public FlowOrderResult confirmPayment(String saleCode,String flowOrder){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if("pagada".equals(order.getStatus())||"PAGO_REVISAR".equals(order.getStatus()))return result(order);
  if(!"pendiente_pago".equals(order.getStatus())&&!"VENCIDA".equals(order.getStatus()))
   throw new IllegalStateException("La orden no está pendiente de pago ni tiene una reserva vencida");
  if(!hasStockForOrder(order)){
   order.setStatus("PAGO_REVISAR");
   order.setPaymentReviewNote("Pago recibido sin stock disponible. Requiere resolución manual; no se descontó inventario.");
   order.setFlowOrder(flowOrder);
   return result(orders.save(order));
  }
  return applyPaidStock(order,flowOrder,"VENTA","SYSTEM");
 }

 @Transactional
 public AdminOrderView createPosSale(PosSaleRequest request,String actor){
  if(request==null||request.items()==null||request.items().isEmpty())
   throw new IllegalArgumentException("Agregue al menos un producto a la venta");
  String method=request.paymentMethod()==null?"":request.paymentMethod().toUpperCase(java.util.Locale.ROOT);
  if(!List.of("CASH","BANK_TRANSFER").contains(method))
   throw new IllegalArgumentException("El POS solo permite efectivo o transferencia");
  CreateFlowOrderRequest orderRequest=new CreateFlowOrderRequest(
   request.buyerName()==null||request.buyerName().isBlank()?"Cliente mostrador":request.buyerName().trim(),
   request.buyerEmail()==null?"":request.buyerEmail().trim(),request.buyerPhone(),null,
   request.buyerRut(),null,null,"RETIRO",BigDecimal.ZERO,request.items());
  FlowOrderResult pending=createPendingOrder(orderRequest,method);
  PurchaseOrder order=orders.findBySaleCodeForUpdate(pending.saleCode())
   .orElseThrow(()->new NoSuchElementException("No se pudo recuperar la venta POS"));
  if(!hasStockForOrder(order))throw new IllegalStateException("Stock insuficiente para completar la venta POS");
  order.setPaymentReviewedBy(actor);
  applyPaidStock(order,"POS-"+method,"VENTA_POS",actor);
  return adminOrderView(orders.save(order));
 }

 @Transactional
 public AdminOrderView approveReviewedPayment(String saleCode,String actor,String note){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!"PAGO_REVISAR".equals(order.getStatus()))throw new IllegalStateException("La orden no está pendiente de revisión de pago");
  if(!hasStockForOrder(order))throw new IllegalStateException("Aún no hay stock disponible para aceptar este pago");
  applyPaidStock(order,order.getFlowOrder(),"VENTA",actor);
  order.setPaymentReviewedAt(java.time.LocalDateTime.now());
  order.setPaymentReviewedBy(actor);
  order.setPaymentReviewNote(note==null||note.isBlank()?"Pago aprobado tras revisión de stock":note.trim());
  return adminOrderView(orders.save(order));
 }

 @Transactional
 public AdminOrderView recordReviewedPaymentRefund(String saleCode,String actor,String note){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!"PAGO_REVISAR".equals(order.getStatus()))throw new IllegalStateException("La orden no está pendiente de revisión de pago");
  if(note==null||note.isBlank())throw new IllegalArgumentException("Indique la referencia del reembolso realizado");
  order.setStatus("REEMBOLSADA");
  order.setPaymentReviewedAt(java.time.LocalDateTime.now());
  order.setPaymentReviewedBy(actor);
  order.setPaymentReviewNote(note.trim());
  return adminOrderView(orders.save(order));
 }

 @Transactional
 public int expirePendingReservations(){
  java.time.LocalDateTime now=java.time.LocalDateTime.now();
  List<PurchaseOrder> expired=orders.findAllByStatusAndReservationExpiresAtLessThanEqual("pendiente_pago",now);
  int count=0;
  for(PurchaseOrder candidate:expired){
   PurchaseOrder order=orders.findBySaleCodeForUpdate(candidate.getSaleCode()).orElse(null);
   if(order!=null&&"pendiente_pago".equals(order.getStatus())&&order.getReservationExpiresAt()!=null
      &&!order.getReservationExpiresAt().isAfter(now)){
    order.setStatus("VENCIDA");
    orders.save(order);
    count++;
   }
  }
  return count;
 }

 private boolean hasStockForOrder(PurchaseOrder order){
  Map<Long,Integer> required=new TreeMap<>();
  for(OrderLine line:order.getItems())required.merge(line.getProduct().getId(),line.getQuantity(),Math::addExact);
  java.time.LocalDateTime now=java.time.LocalDateTime.now();
  for(var entry:required.entrySet()){
   Product product=products.findByIdForUpdate(entry.getKey()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   long reserved=orders.reservedQuantityExcludingOrder(product.getId(),now,order.getId());
   if(product.getStock()==null||product.getStock()-reserved<entry.getValue())return false;
  }
  return true;
 }

 private FlowOrderResult applyPaidStock(PurchaseOrder order,String flowOrder,String movementType,String actor){
  Map<Long,Integer> required=new TreeMap<>();
  for(OrderLine line:order.getItems())required.merge(line.getProduct().getId(),line.getQuantity(),Math::addExact);
  for(var entry:required.entrySet()){
   Product product=products.findByIdForUpdate(entry.getKey()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   int before=product.getStock()==null?0:product.getStock();
   int after=before-entry.getValue();
   if(after<0)throw new IllegalStateException("Stock insuficiente para "+product.getSku());
   product.setStock(after);
   product.setStatus(after>0?"Activo":"Agotado");
   products.save(product);
   stockMovements.record(product,-entry.getValue(),before,after,movementType,order.getSaleCode(),actor,
    "Salida por venta "+order.getSaleCode());
  }
  order.setStatus("pagada");
  order.setFlowOrder(flowOrder);
  order.setPaidAt(java.time.LocalDateTime.now());
  order.setReservationExpiresAt(null);
  order.setPaymentReviewedBy(actor);
  return result(orders.save(order));
 }

 @Transactional
 public PurchaseOrder updateFlowToken(String saleCode,String flowToken){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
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
  return invoiceView(order);
 }

 @Transactional(readOnly=true)
 public InvoiceView getPublicInvoice(String receiptToken){
  PurchaseOrder order=orders.findByReceiptToken(receiptToken).orElseGet(() ->
   orders.findBySaleCode(receiptToken).filter(existing->existing.getReceiptToken()==null)
    .orElseThrow(()->new NoSuchElementException("Comprobante no encontrado")));
  return invoiceView(order);
 }

 private InvoiceView invoiceView(PurchaseOrder order){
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
   .map(this::adminOrderView).toList();
 }

 @Transactional
 public AdminOrderView cancelPendingOrder(String saleCode){
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
  if(!"pendiente_pago".equals(order.getStatus()))throw new IllegalStateException("Solo se pueden cancelar órdenes pendientes de pago");
  order.setStatus("CANCELADA");orders.save(order);
  return adminOrderView(order);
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
  confirmPayment(saleCode,"MANUAL-"+order.getPaymentMethod());
  return adminOrderView(orders.findBySaleCode(saleCode).orElseThrow());
 }

 @Transactional(readOnly=true)
 public PurchaseOrder getOrder(String saleCode){
  return orders.findBySaleCode(saleCode).orElseThrow(()->new NoSuchElementException("Orden no encontrada"));
 }

 private FlowOrderResult result(PurchaseOrder order){
  return new FlowOrderResult(order.getSaleCode(),order.getFlowToken(),order.getTotalAmount(),order.getStatus(),
   order.getReceiptToken()==null?order.getSaleCode():order.getReceiptToken());
 }
 private AdminOrderView adminOrderView(PurchaseOrder order){
  return new AdminOrderView(order.getSaleCode(),order.getBuyerName(),order.getBuyerEmail(),order.getStatus(),
   order.getCreatedAt(),order.getTotalAmount(),order.getPaymentMethod(),order.getBuyerPhone(),
   order.getNetAmount(),order.getTaxAmount(),order.getShippingCost(),order.isVatEnabled(),order.getVatRatePercent(),
   order.getReservationExpiresAt(),order.getPaymentReviewNote());
 }
}
