package cl.rjoyas.controller;

import cl.rjoyas.entity.*;
import cl.rjoyas.repository.*;
import cl.rjoyas.service.OrderService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/admin/reports")
public class AdminReportsController {
 private final OrderRepository orders;
 private final UserRepository users;
 private final ProductRepository products;
 private final CreditNoteRepository creditNotes;
 private final CreditNoteLineRepository creditNoteLines;
 private final ContactMessageRepository messages;
 public AdminReportsController(OrderRepository orders,UserRepository users,ProductRepository products,
                               CreditNoteRepository creditNotes,CreditNoteLineRepository creditNoteLines,ContactMessageRepository messages){
  this.orders=orders;this.users=users;this.products=products;this.creditNotes=creditNotes;this.creditNoteLines=creditNoteLines;this.messages=messages;
 }

 public record ProfitabilityProduct(String sku,String title,long unitsSold,BigDecimal incomeTotal,
                                    BigDecimal costTotal,BigDecimal netProfit,BigDecimal marginPercent,boolean costMissing){}
 public record ProfitabilityReport(List<ProfitabilityProduct> products,long unitsSold,BigDecimal incomeTotal,
                                   BigDecimal costTotal,BigDecimal netProfit,BigDecimal marginPercent){}

 @GetMapping("/profitability")
 @Transactional(readOnly=true)
 public ProfitabilityReport profitability(@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to){
  if(from!=null&&to!=null&&from.isAfter(to))throw new IllegalArgumentException("La fecha Desde debe ser anterior a Hasta");
  Map<String,ProfitAccumulator> grouped=new HashMap<>();
  for(PurchaseOrder order:orders.findAll()){
   if(!inRange(order.getCreatedAt(),from,to)||!("pagada".equalsIgnoreCase(order.getStatus())||"DEVUELTA_NC".equalsIgnoreCase(order.getStatus())))continue;
   for(OrderLine line:order.getItems()){
    long returned=Optional.ofNullable(creditNoteLines.returnedQuantity(line.getId())).orElse(0L);
    long remaining=Math.max(0L,line.getQuantity()-returned);
    BigDecimal refund=Optional.ofNullable(creditNoteLines.refundedAmount(line.getId())).orElse(BigDecimal.ZERO);
    BigDecimal income=line.getSubtotal().subtract(refund).max(BigDecimal.ZERO);
    BigDecimal unitCost=Optional.ofNullable(line.getUnitCost()).orElse(BigDecimal.ZERO);
    BigDecimal cost=unitCost.multiply(BigDecimal.valueOf(remaining));
    String key=line.getProductSku()+"|"+line.getProductTitle();
    grouped.computeIfAbsent(key,ignored->new ProfitAccumulator(line.getProductSku(),line.getProductTitle()))
     .add(remaining,income,cost,line.getUnitCost()==null);
   }
  }
  List<ProfitabilityProduct> rows=grouped.values().stream().map(ProfitAccumulator::view)
   .sorted(java.util.Comparator.comparing(ProfitabilityProduct::sku)).toList();
  long units=rows.stream().mapToLong(ProfitabilityProduct::unitsSold).sum();
  BigDecimal income=sum(rows,ProfitabilityProduct::incomeTotal),cost=sum(rows,ProfitabilityProduct::costTotal);
  BigDecimal profit=income.subtract(cost);
  return new ProfitabilityReport(rows,units,income,cost,profit,margin(profit,income));
 }

 @GetMapping("/export.xlsx")
 @Transactional(readOnly=true)
 public ResponseEntity<byte[]> export(@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,
                                     @RequestParam(defaultValue="all") String section,
                                     @RequestParam(required=false) String status) throws IOException{
  if(from!=null&&to!=null&&from.isAfter(to))throw new IllegalArgumentException("La fecha Desde debe ser anterior a Hasta");
  try(Workbook workbook=new XSSFWorkbook();ByteArrayOutputStream output=new ByteArrayOutputStream()){
   switch(section.toLowerCase(Locale.ROOT)){
    case "all"->{
     salesSheet(workbook.createSheet("Ventas"),from,to,null);
     creditNotesSheet(workbook.createSheet("Notas de crédito"),from,to);
     customersSheet(workbook.createSheet("Clientes"),from,to);
     catalogSheet(workbook.createSheet("Catálogo"));
     messagesSheet(workbook.createSheet("Mensajes y reclamos"),from,to);
     profitabilitySheet(workbook.createSheet("Ganancias"),from,to);
    }
    case "sales"->salesSheet(workbook.createSheet("Ventas"),from,to,status);
    case "credit-notes"->creditNotesSheet(workbook.createSheet("Notas de crédito"),from,to);
    case "users"->customersSheet(workbook.createSheet("Clientes"),from,to);
    case "catalog"->catalogSheet(workbook.createSheet("Catálogo"));
    case "messages"->messagesSheet(workbook.createSheet("Mensajes y reclamos"),from,to);
    case "profitability"->profitabilitySheet(workbook.createSheet("Ganancias"),from,to);
    default->throw new IllegalArgumentException("Sección de reporte no válida");
   }
   workbook.write(output);
   return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=reporte-r-joyas-"+section.toLowerCase(Locale.ROOT)+".xlsx")
    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
    .body(output.toByteArray());
  }
 }

 private void salesSheet(Sheet sheet,LocalDate from,LocalDate to,String status){
  header(sheet,"Código de venta","Cliente","Correo","Teléfono","Medio de pago","Estado",
   "Fecha de creación","Fecha de pago","Neto CLP","IVA CLP","Despacho CLP","Total CLP");
  int rowIndex=1;
  int paidCount=0,cancelledCount=0;
  BigDecimal paidTotal=BigDecimal.ZERO,cancelledTotal=BigDecimal.ZERO;
  for(PurchaseOrder order:orders.findAll()){
   if(!inRange(order.getCreatedAt(),from,to)
    ||(status!=null&&!status.isBlank()&&!status.equalsIgnoreCase(order.getStatus())))continue;
   Row row=sheet.createRow(rowIndex++);text(row,0,order.getSaleCode());text(row,1,order.getBuyerName());
   text(row,2,order.getBuyerEmail());text(row,3,order.getBuyerPhone());text(row,4,order.getPaymentMethod());
   text(row,5,order.getStatus());text(row,6,formatDate(order.getCreatedAt()));
   text(row,7,order.getPaidAt()==null?"":formatDate(order.getPaidAt()));number(row,8,order.getNetAmount());
   number(row,9,order.getTaxAmount());number(row,10,order.getShippingCost());number(row,11,order.getTotalAmount());
   if("pagada".equalsIgnoreCase(order.getStatus())||"DEVUELTA_NC".equalsIgnoreCase(order.getStatus())){
    paidCount++;paidTotal=paidTotal.add(order.getTotalAmount());
   }else if("CANCELADA".equalsIgnoreCase(order.getStatus())){
    cancelledCount++;cancelledTotal=cancelledTotal.add(order.getTotalAmount());
   }
  }
  int lastDataRow=rowIndex-1;
  rowIndex++;
  summary(sheet,rowIndex++,"Total de ventas",lastDataRow);
  summary(sheet,rowIndex++,"Ventas pagadas (incluye devueltas con nota de crédito)",paidCount);
  summary(sheet,rowIndex++,"Monto bruto de ventas pagadas CLP",paidTotal);
  summary(sheet,rowIndex++,"Ventas canceladas",cancelledCount);
  summary(sheet,rowIndex,"Monto de ventas canceladas CLP",cancelledTotal);
  autosize(sheet,12,lastDataRow);
 }

 private void creditNotesSheet(Sheet sheet,LocalDate from,LocalDate to){
  header(sheet,"Folio NC","Venta asociada","Cliente","RUT","Correo","Teléfono","Motivo",
   "Fecha de emisión","Productos y cantidades","Monto reembolsado CLP");
  int rowIndex=1;
  BigDecimal refunded=BigDecimal.ZERO;
  for(CreditNote note:creditNotes.findAll()){
   if(!inRange(note.getCreatedAt(),from,to))continue;
   PurchaseOrder order=note.getOrder();
   String items=note.getItems().stream()
    .map(item->item.getProductSku()+" × "+item.getQuantity())
    .collect(java.util.stream.Collectors.joining("; "));
   Row row=sheet.createRow(rowIndex++);text(row,0,note.getCode());text(row,1,order.getSaleCode());
   text(row,2,order.getBuyerName());text(row,3,order.getBuyerRut());text(row,4,order.getBuyerEmail());
   text(row,5,order.getBuyerPhone());text(row,6,note.getReason());text(row,7,formatDate(note.getCreatedAt()));
   text(row,8,items);number(row,9,note.getAmount());
   refunded=refunded.add(note.getAmount());
  }
  int lastDataRow=rowIndex-1;
  rowIndex++;
  summary(sheet,rowIndex++,"Total de notas de crédito",lastDataRow);
  summary(sheet,rowIndex,"Total reembolsado CLP",refunded);
  autosize(sheet,10,lastDataRow);
 }

 private void customersSheet(Sheet sheet,LocalDate from,LocalDate to){
  header(sheet,"ID","Nombre","Correo","Rol","RUT","Teléfono","Registro","Proveedor");
  int rowIndex=1;
  for(User user:users.findAll()){
   if(user.getCreatedAt()!=null&&!inRange(user.getCreatedAt(),from,to))continue;
   Row row=sheet.createRow(rowIndex++);number(row,0,user.getId());text(row,1,user.getName());text(row,2,user.getEmail());
   text(row,3,user.getRole());text(row,4,user.getRut());text(row,5,user.getPhone());
   text(row,6,user.getCreatedAt()==null?"":formatDate(user.getCreatedAt()));text(row,7,user.getAuthProvider());
  }
  int lastDataRow=rowIndex-1;
  summary(sheet,rowIndex+1,"Total de usuarios registrados",lastDataRow);
  autosize(sheet,8,lastDataRow);
 }

 private void catalogSheet(Sheet sheet){
  header(sheet,"SKU","Producto","Categoría","Stock","Costo CLP","Precio venta CLP","Valorización costo CLP","Descuento %","Estado");
  int rowIndex=1;
  long stock=0;
  BigDecimal inventoryCost=BigDecimal.ZERO;
  int missingCosts=0;
  for(Product product:products.findAll()){
   Row row=sheet.createRow(rowIndex++);text(row,0,product.getSku());text(row,1,product.getTitle());text(row,2,product.getCategory());
   number(row,3,product.getStock());number(row,4,product.getCostPrice());number(row,5,product.getPrice());
   number(row,6,(product.getCostPrice()==null?BigDecimal.ZERO:product.getCostPrice()).multiply(BigDecimal.valueOf(product.getStock()==null?0:product.getStock())));
   number(row,7,product.getDiscountPercent());text(row,8,product.getStatus());
   int quantity=product.getStock()==null?0:product.getStock();
   stock+=quantity;
   if(product.getCostPrice()==null)missingCosts++;
   else inventoryCost=inventoryCost.add(product.getCostPrice().multiply(BigDecimal.valueOf(quantity)));
  }
  int lastDataRow=rowIndex-1;
  rowIndex++;
  summary(sheet,rowIndex++,"Total de productos",lastDataRow);
  summary(sheet,rowIndex++,"Total de unidades en stock",stock);
  summary(sheet,rowIndex++,"Valorización del inventario al costo CLP",inventoryCost);
  summary(sheet,rowIndex,"Productos sin costo registrado",missingCosts);
  autosize(sheet,9,lastDataRow);
 }

 private void messagesSheet(Sheet sheet,LocalDate from,LocalDate to){
  header(sheet,"ID","Nombre","Correo","Teléfono","Tipo","Estado","Fecha","Mensaje");
  int rowIndex=1;
  for(ContactMessage message:messages.findAll()){
   if(!inRange(message.getCreatedAt(),from,to))continue;
   Row row=sheet.createRow(rowIndex++);number(row,0,message.getId());text(row,1,message.getName());text(row,2,message.getEmail());
   text(row,3,message.getPhone());text(row,4,message.getType());text(row,5,message.getStatus());
   text(row,6,formatDate(message.getCreatedAt()));text(row,7,message.getMessage());
  }
  autosize(sheet,8);
 }

 private boolean inRange(LocalDateTime timestamp,LocalDate from,LocalDate to){
  return timestamp!=null&&(from==null||!timestamp.toLocalDate().isBefore(from))&&(to==null||!timestamp.toLocalDate().isAfter(to));
 }
 private void profitabilitySheet(Sheet sheet,LocalDate from,LocalDate to){
  ProfitabilityReport report=profitability(from,to);
  header(sheet,"SKU","Producto","Unidades vendidas","Ingreso total CLP","Costo total CLP","Ganancia neta CLP","Margen %","Costo no registrado");
  int rowIndex=1;
  for(ProfitabilityProduct product:report.products()){
   Row row=sheet.createRow(rowIndex++);text(row,0,product.sku());text(row,1,product.title());number(row,2,product.unitsSold());
   number(row,3,product.incomeTotal());number(row,4,product.costTotal());number(row,5,product.netProfit());
   number(row,6,product.marginPercent());text(row,7,product.costMissing()?"Sí":"No");
  }
  Row total=sheet.createRow(rowIndex);text(total,0,"TOTAL");number(total,2,report.unitsSold());number(total,3,report.incomeTotal());
  number(total,4,report.costTotal());number(total,5,report.netProfit());number(total,6,report.marginPercent());
  autosize(sheet,8);
 }
 private String formatDate(LocalDateTime value){return value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'hrs'"));}
 private BigDecimal sum(List<ProfitabilityProduct> rows,java.util.function.Function<ProfitabilityProduct,BigDecimal> getter){
  return rows.stream().map(getter).reduce(BigDecimal.ZERO,BigDecimal::add);
 }
 private BigDecimal margin(BigDecimal profit,BigDecimal income){
  return income.signum()==0?BigDecimal.ZERO:profit.multiply(BigDecimal.valueOf(100)).divide(income,2,RoundingMode.HALF_UP);
 }
 private final class ProfitAccumulator {
  private final String sku,title;
  private long units;
  private BigDecimal income=BigDecimal.ZERO,cost=BigDecimal.ZERO;
  private boolean missingCost;
  private ProfitAccumulator(String sku,String title){this.sku=sku;this.title=title;}
  private void add(long quantity,BigDecimal revenue,BigDecimal itemCost,boolean missing){
   units+=quantity;income=income.add(revenue);cost=cost.add(itemCost);missingCost|=missing;
  }
  private ProfitabilityProduct view(){
   BigDecimal profit=income.subtract(cost);
   return new ProfitabilityProduct(sku,title,units,income,cost,profit,margin(profit,income),missingCost);
  }
 }
 private void header(Sheet sheet,String... columns){Row row=sheet.createRow(0);for(int i=0;i<columns.length;i++)text(row,i,columns[i]);}
 private void text(Row row,int column,String value){if(value!=null)row.createCell(column).setCellValue(value);}
 private void number(Row row,int column,Number value){if(value!=null)row.createCell(column).setCellValue(value.doubleValue());}
 private void number(Row row,int column,BigDecimal value){if(value!=null)row.createCell(column).setCellValue(value.doubleValue());}
 private void summary(Sheet sheet,int rowIndex,String label,Number value){
  Row row=sheet.createRow(rowIndex);text(row,0,label);number(row,1,value);
 }
 private void autosize(Sheet sheet,int columns){
  autosize(sheet,columns,sheet.getLastRowNum());
 }
 private void autosize(Sheet sheet,int columns,int lastDataRow){
  Workbook workbook=sheet.getWorkbook();
  Font headingFont=workbook.createFont();headingFont.setBold(true);headingFont.setColor(IndexedColors.WHITE.getIndex());
  CellStyle headingStyle=workbook.createCellStyle();headingStyle.setFont(headingFont);
  headingStyle.setFillForegroundColor(IndexedColors.GREY_80_PERCENT.getIndex());
  headingStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
  headingStyle.setWrapText(true);headingStyle.setVerticalAlignment(VerticalAlignment.CENTER);
  CellStyle bodyStyle=workbook.createCellStyle();bodyStyle.setWrapText(true);
  bodyStyle.setVerticalAlignment(VerticalAlignment.TOP);
  for(Row row:sheet){
   for(Cell cell:row)cell.setCellStyle(row.getRowNum()==0?headingStyle:bodyStyle);
  }
  if(sheet.getRow(0)!=null)sheet.getRow(0).setHeightInPoints(30);
  sheet.createFreezePane(0,1);
  if(lastDataRow>0)sheet.setAutoFilter(new CellRangeAddress(0,lastDataRow,0,columns-1));
  sheet.setDisplayGridlines(false);sheet.setFitToPage(true);sheet.setAutobreaks(true);
  PrintSetup printSetup=sheet.getPrintSetup();printSetup.setLandscape(true);printSetup.setFitWidth((short)1);printSetup.setFitHeight((short)0);
  for(int i=0;i<columns;i++){
   sheet.autoSizeColumn(i);
   sheet.setColumnWidth(i,Math.min(sheet.getColumnWidth(i),60*256));
  }
 }
}
