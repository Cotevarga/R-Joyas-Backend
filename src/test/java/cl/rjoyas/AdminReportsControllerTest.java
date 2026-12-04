package cl.rjoyas;

import cl.rjoyas.controller.AdminReportsController;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayInputStream;
import static org.junit.jupiter.api.Assertions.*;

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
