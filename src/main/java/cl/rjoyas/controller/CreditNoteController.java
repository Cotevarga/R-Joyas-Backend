package cl.rjoyas.controller;

import cl.rjoyas.service.CreditNoteService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@CrossOrigin(origins={"http://localhost:5173","http://127.0.0.1:5173"},allowCredentials="true")
public class CreditNoteController {
 private final CreditNoteService creditNotes;
 public CreditNoteController(CreditNoteService creditNotes){this.creditNotes=creditNotes;}
 @GetMapping("/credit-notes") public List<CreditNoteService.CreditNoteView> list(){return creditNotes.list();}
 @GetMapping("/credit-notes/{code}") public CreditNoteService.CreditNoteView get(@PathVariable String code){return creditNotes.get(code);}
 @PostMapping("/orders/{saleCode}/credit-notes")
 public CreditNoteService.CreditNoteView issue(@PathVariable String saleCode,@RequestBody CreditNoteService.IssueRequest request){
  return creditNotes.issue(saleCode,request);
 }
}
