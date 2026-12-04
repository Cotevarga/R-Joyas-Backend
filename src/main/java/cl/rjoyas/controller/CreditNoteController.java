package cl.rjoyas.controller;

import cl.rjoyas.service.CreditNoteService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class CreditNoteController {
 private final CreditNoteService creditNotes;
 public CreditNoteController(CreditNoteService creditNotes){this.creditNotes=creditNotes;}
 @GetMapping("/credit-notes") public List<CreditNoteService.CreditNoteView> list(){return creditNotes.list();}
 @GetMapping("/credit-notes/{code}") public CreditNoteService.CreditNoteView get(@PathVariable String code){return creditNotes.get(code);}
 @PostMapping("/orders/{saleCode}/credit-notes")
 public CreditNoteService.CreditNoteView issue(@PathVariable String saleCode,@RequestBody CreditNoteService.IssueRequest request,
                                                Authentication authentication){
  return creditNotes.issue(saleCode,request,authentication.getName());
 }
}
