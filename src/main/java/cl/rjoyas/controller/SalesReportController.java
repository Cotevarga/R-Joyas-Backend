package cl.rjoyas.controller;

import cl.rjoyas.service.OrderService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports")
public class SalesReportController {
 private final OrderService orders;
 public SalesReportController(OrderService orders){this.orders=orders;}

 @GetMapping("/sales.xlsx")
 public ResponseEntity<byte[]> salesReport() throws IOException{
  List<OrderService.AdminOrderView> rows=orders.listOrders(null);
  try(Workbook workbook=new XSSFWorkbook();ByteArrayOutputStream output=new ByteArrayOutputStream()){
   Sheet sheet=workbook.createSheet("Ventas");
   Row header=sheet.createRow(0);
   String[] columns={"Código","Cliente","Correo","Estado","Fecha","Total CLP"};
   for(int i=0;i<columns.length;i++){header.createCell(i).setCellValue(columns[i]);}
   int index=1;
   for(var order:rows){
    Row row=sheet.createRow(index++);
    row.createCell(0).setCellValue(order.saleCode());
    row.createCell(1).setCellValue(order.buyerName());
    row.createCell(2).setCellValue(order.buyerEmail());
    row.createCell(3).setCellValue(order.status());
    row.createCell(4).setCellValue(order.createdAt().toString());
    row.createCell(5).setCellValue(order.totalAmount().doubleValue());
   }
   for(int i=0;i<columns.length;i++)sheet.autoSizeColumn(i);
   workbook.write(output);
   return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=reporte-ventas.xlsx")
    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
    .body(output.toByteArray());
  }
 }
}
