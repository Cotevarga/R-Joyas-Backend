package cl.rjoyas.service;

import cl.rjoyas.entity.*;
import cl.rjoyas.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CreditNoteService {
 private final OrderRepository orders;
 private final ProductRepository products;
 private final CreditNoteRepository creditNotes;
 private final CreditNoteLineRepository creditNoteLines;
 private final StockMovementService stockMovements;
 public CreditNoteService(OrderRepository orders,ProductRepository products,CreditNoteRepository creditNotes,
                          CreditNoteLineRepository creditNoteLines,StockMovementService stockMovements){
  this.orders=orders;this.products=products;this.creditNotes=creditNotes;this.creditNoteLines=creditNoteLines;
  this.stockMovements=stockMovements;
 }
 public record ReturnLineRequest(Long orderItemId,Integer quantity){}
 public record IssueRequest(String reason,List<ReturnLineRequest> items){}
 public record CreditNoteLineView(String sku,String title,Integer quantity,BigDecimal unitRefund,BigDecimal subtotal){}
 public record CreditNoteView(String code,String saleCode,
                               @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") LocalDateTime createdAt,
                               String reason,BigDecimal amount,List<CreditNoteLineView> items){}

 @Transactional
 public CreditNoteView issue(String saleCode,IssueRequest request){
  return issue(saleCode,request,"ADMIN");
 }

 @Transactional
 public CreditNoteView issue(String saleCode,IssueRequest request,String actor){
  if(request.reason()==null||request.reason().isBlank())throw new IllegalArgumentException("Indique el motivo de la devolución");
  if(request.items()==null||request.items().isEmpty())throw new IllegalArgumentException("Seleccione al menos un producto");
  PurchaseOrder order=orders.findBySaleCodeForUpdate(saleCode).orElseThrow(()->new NoSuchElementException("Venta no encontrada"));
  if(!"pagada".equalsIgnoreCase(order.getStatus()))throw new IllegalStateException("Solo se pueden devolver ventas pagadas");

  Map<Long,Integer> requested=new HashMap<>();
  for(ReturnLineRequest item:request.items()){
   if(item.orderItemId()==null||item.quantity()==null||item.quantity()<1)throw new IllegalArgumentException("Cantidad devuelta inválida");
   requested.merge(item.orderItemId(),item.quantity(),Integer::sum);
  }
  Map<Long,OrderLine> purchasedLines=new HashMap<>();
  for(OrderLine line:order.getItems())purchasedLines.put(line.getId(),line);
  for(Long orderItemId:requested.keySet())
   if(!purchasedLines.containsKey(orderItemId))throw new IllegalArgumentException("El producto no pertenece a esta venta");
  List<Map.Entry<Long,Integer>> orderedReturns=new ArrayList<>(requested.entrySet());
  orderedReturns.sort(Comparator.comparing(entry->purchasedLines.get(entry.getKey()).getProduct().getId()));

  CreditNote note=new CreditNote();note.setCode("NC-"+java.time.Year.now()+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase());
  note.setOrder(order);note.setReason(request.reason().trim());
  BigDecimal total=BigDecimal.ZERO;
  Map<Long,Long> projectedReturnedQuantities=new HashMap<>();
  for(OrderLine line:order.getItems())projectedReturnedQuantities.put(line.getId(),Optional.ofNullable(creditNoteLines.returnedQuantity(line.getId())).orElse(0L));
  for(var entry:orderedReturns){
   OrderLine original=purchasedLines.get(entry.getKey());
   if(original==null)throw new IllegalArgumentException("El producto no pertenece a esta venta");
   long returnedBefore=projectedReturnedQuantities.get(original.getId());
   if(returnedBefore+entry.getValue()>original.getQuantity())throw new IllegalArgumentException("La cantidad devuelta supera lo comprado");
   projectedReturnedQuantities.put(original.getId(),returnedBefore+entry.getValue());
   BigDecimal refundUnit=original.getSubtotal().divide(BigDecimal.valueOf(original.getQuantity()),0,RoundingMode.HALF_UP);
   BigDecimal subtotal=refundUnit.multiply(BigDecimal.valueOf(entry.getValue()));
   CreditNoteLine line=new CreditNoteLine();line.setOrderLine(original);line.setProductSku(original.getProductSku());
   line.setProductTitle(original.getProductTitle());line.setQuantity(entry.getValue());line.setUnitRefund(refundUnit);line.setSubtotal(subtotal);
   note.addItem(line);total=total.add(subtotal);

   Product product=products.findByIdForUpdate(original.getProduct().getId()).orElseThrow(()->new NoSuchElementException("Producto no encontrado"));
   int before=product.getStock()==null?0:product.getStock();
   int after;
   try{after=Math.addExact(before,entry.getValue());}
   catch(ArithmeticException ex){throw new IllegalStateException("El stock supera el rango permitido al registrar la devolución",ex);}
   product.setStock(after);product.setStatus("Activo");products.save(product);
   stockMovements.record(product,entry.getValue(),before,product.getStock(),"DEVOLUCION",note.getCode(),actor,
    "Reposición por nota de crédito "+note.getCode());
  }
  note.setAmount(total);
  note=creditNotes.save(note);
  boolean fullyReturned=order.getItems().stream().allMatch(line->
   projectedReturnedQuantities.get(line.getId())>=line.getQuantity());
  if(fullyReturned){order.setStatus("DEVUELTA_NC");orders.save(order);}
  return view(note);
 }

 @Transactional(readOnly=true)
 public List<CreditNoteView> list(){
  return creditNotes.findAll(Sort.by(Sort.Direction.DESC,"createdAt")).stream().map(this::view).toList();
 }

 @Transactional(readOnly=true)
 public CreditNoteView get(String code){
  CreditNote note=creditNotes.findAll().stream().filter(item->item.getCode().equals(code)).findFirst()
   .orElseThrow(()->new NoSuchElementException("Nota de crédito no encontrada"));
  return view(note);
 }

 private CreditNoteView view(CreditNote note){
  return new CreditNoteView(note.getCode(),note.getOrder().getSaleCode(),note.getCreatedAt(),note.getReason(),note.getAmount(),
   note.getItems().stream().map(line->new CreditNoteLineView(line.getProductSku(),line.getProductTitle(),line.getQuantity(),line.getUnitRefund(),line.getSubtotal())).toList());
 }
}
