package cl.rjoyas.controller;

import cl.rjoyas.service.StockMovementService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasRole('ADMIN')")
public class StockMovementController {
 private final StockMovementService movements;

 public StockMovementController(StockMovementService movements) {
  this.movements = movements;
 }

 @GetMapping("/movements")
 public List<StockMovementService.MovementView> recent(@RequestParam(defaultValue = "100") int limit) {
  return movements.recent(limit);
 }
}
