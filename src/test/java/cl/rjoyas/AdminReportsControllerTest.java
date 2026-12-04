package cl.rjoyas;

import cl.rjoyas.controller.AdminReportsController;
import cl.rjoyas.entity.*;
import cl.rjoyas.repository.*;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class AdminReportsControllerTest {
 @Autowired AdminReportsController reports;

 @Test void exportsAllAdminReportSheetsAsAnExcelWorkbook() throws Exception{
  var response=reports.export(null,null,"all",null);
  assertEquals(200,response.getStatusCode().value());
  assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("reporte-r-joyas-all.xlsx"));
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))){
   assertEquals("Ventas",workbook.getSheetAt(0).getSheetName());
   assertEquals(6,workbook.getNumberOfSheets());
   assertEquals("Notas de crédito",workbook.getSheetAt(1).getSheetName());
   assertEquals("Clientes",workbook.getSheetAt(2).getSheetName());
   assertEquals("Catálogo",workbook.getSheetAt(3).getSheetName());
   assertEquals("Mensajes y reclamos",workbook.getSheetAt(4).getSheetName());
   assertEquals("Ganancias",workbook.getSheetAt(5).getSheetName());
  }
 }

 @Test void exportsOnlyTheRequestedReportSheet() throws Exception{
  assertSingleReport("messages","Mensajes y reclamos","ID");
  assertSingleReport("sales","Ventas","Código de venta");
  assertSingleReport("credit-notes","Notas de crédito","Folio NC");
 }

 @Test void exportsFilteredTotalsAndCurrentInventory() throws Exception{
  var orders=mock(OrderRepository.class);
  var users=mock(UserRepository.class);
  var products=mock(ProductRepository.class);
  var notes=mock(CreditNoteRepository.class);
  var controller=new AdminReportsController(orders,users,products,notes,mock(CreditNoteLineRepository.class),mock(ContactMessageRepository.class));
  var paid=order("pagada",1000,"2026-01-02");
  var returned=order("DEVUELTA_NC",500,"2026-01-02");
  var cancelled=order("CANCELADA",300,"2026-01-02");
  var pending=order("pendiente_pago",900,"2026-01-02");
  var outside=order("pagada",8000,"2025-12-01");
  when(orders.findAll()).thenReturn(List.of(paid,returned,cancelled,pending,outside));
  var user=new User();user.setCreatedAt(LocalDate.parse("2026-01-02").atStartOfDay());
  var oldUser=new User();oldUser.setCreatedAt(LocalDate.parse("2025-12-01").atStartOfDay());
  when(users.findAll()).thenReturn(List.of(user,oldUser));
  var first=new Product();first.setStock(3);first.setCostPrice(BigDecimal.valueOf(200));
  var second=new Product();second.setStock(2);
  when(products.findAll()).thenReturn(List.of(first,second));
  var note=new CreditNote();note.setOrder(paid);note.setAmount(BigDecimal.valueOf(250));note.setCreatedAt(LocalDate.parse("2026-01-02").atStartOfDay());
  when(notes.findAll()).thenReturn(List.of(note));
  var date=LocalDate.parse("2026-01-02");
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(controller.export(date,date,"all",null).getBody()))){
   var sales=workbook.getSheet("Ventas");
   assertEquals(4,summaryValue(sales,"Total de ventas"));
   assertEquals(2,summaryValue(sales,"Ventas pagadas (incluye devueltas con nota de crédito)"));
   assertEquals(1500,summaryValue(sales,"Monto bruto de ventas pagadas CLP"));
   assertEquals(1,summaryValue(sales,"Ventas canceladas"));
   assertEquals(300,summaryValue(sales,"Monto de ventas canceladas CLP"));
   assertEquals(1,summaryValue(workbook.getSheet("Clientes"),"Total de usuarios registrados"));
   assertEquals(2,summaryValue(workbook.getSheet("Catálogo"),"Total de productos"));
   assertEquals(5,summaryValue(workbook.getSheet("Catálogo"),"Total de unidades en stock"));
   assertEquals(600,summaryValue(workbook.getSheet("Catálogo"),"Valorización del inventario al costo CLP"));
   assertEquals(1,summaryValue(workbook.getSheet("Catálogo"),"Productos sin costo registrado"));
   assertEquals(250,summaryValue(workbook.getSheet("Notas de crédito"),"Total reembolsado CLP"));
  }
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(controller.export(date,date,"sales","CANCELADA").getBody()))){
   assertEquals(1,summaryValue(workbook.getSheetAt(0),"Total de ventas"));
   assertEquals(0,summaryValue(workbook.getSheetAt(0),"Monto bruto de ventas pagadas CLP"));
   assertEquals(1,summaryValue(workbook.getSheetAt(0),"Ventas canceladas"));
  }
 }

 private PurchaseOrder order(String status,int amount,String date){
  var order=new PurchaseOrder();order.setStatus(status);order.setTotalAmount(BigDecimal.valueOf(amount));
  order.setCreatedAt(LocalDate.parse(date).atStartOfDay());return order;
 }
 private double summaryValue(org.apache.poi.ss.usermodel.Sheet sheet,String label){
  for(var row:sheet)if(row.getCell(0)!=null&&label.equals(row.getCell(0).getStringCellValue()))return row.getCell(1).getNumericCellValue();
  fail("Missing summary: "+label);return 0;
 }

 private void assertSingleReport(String section,String sheetName,String firstHeader) throws Exception {
  var response=reports.export(null,null,section,null);
  assertEquals(200,response.getStatusCode().value());
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))){
   assertEquals(1,workbook.getNumberOfSheets());
   var sheet=workbook.getSheetAt(0);
   assertEquals(sheetName,sheet.getSheetName());
   assertEquals(firstHeader,sheet.getRow(0).getCell(0).getStringCellValue());
   assertNotNull(sheet.getPaneInformation());
   assertTrue(sheet.getPrintSetup().getLandscape());
  }
 }
}
