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
  var response=reports.export(null,null,"all");
  assertEquals(200,response.getStatusCode().value());
  assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("reporte-r-joyas-all.xlsx"));
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))){
   assertEquals("Ventas y boletas",workbook.getSheetAt(0).getSheetName());
   assertEquals("Clientes",workbook.getSheetAt(1).getSheetName());
   assertEquals("Catálogo",workbook.getSheetAt(2).getSheetName());
   assertEquals("Mensajes y reclamos",workbook.getSheetAt(3).getSheetName());
   assertEquals("Ganancias",workbook.getSheetAt(4).getSheetName());
  }
 }

 @Test void exportsOnlyTheRequestedReportSheet() throws Exception{
  var response=reports.export(null,null,"messages");
  assertEquals(200,response.getStatusCode().value());
  try(var workbook=WorkbookFactory.create(new ByteArrayInputStream(response.getBody()))){
   assertEquals(1,workbook.getNumberOfSheets());
   assertEquals("Mensajes y reclamos",workbook.getSheetAt(0).getSheetName());
  }
 }
}
