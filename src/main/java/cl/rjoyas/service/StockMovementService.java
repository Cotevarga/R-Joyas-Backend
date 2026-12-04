package cl.rjoyas.service;

import cl.rjoyas.entity.Product;
import cl.rjoyas.entity.StockMovement;
import cl.rjoyas.repository.StockMovementRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockMovementService {
 private final StockMovementRepository movements;

 public StockMovementService(StockMovementRepository movements) {
  this.movements = movements;
 }

 public record MovementView(Long id, Long productId, String productSku, String productTitle,
                            Integer quantityChange, Integer stockBefore, Integer stockAfter,
                            String movementType, String referenceCode, String actor,
                            String note, LocalDateTime createdAt) {}

 public void record(Product product, int change, int before, int after,
                    String type, String reference, String actor, String note) {
  if (change == 0) return;
  StockMovement movement = new StockMovement();
  movement.setProductId(product.getId());
  movement.setProductSku(product.getSku());
  movement.setProductTitle(product.getTitle());
  movement.setQuantityChange(change);
  movement.setStockBefore(before);
  movement.setStockAfter(after);
  movement.setMovementType(type);
  movement.setReferenceCode(reference);
  movement.setActor(actor == null || actor.isBlank() ? "SYSTEM" : actor);
  movement.setNote(note);
  movements.save(movement);
 }

 @Transactional(readOnly = true)
 public List<MovementView> recent(int limit) {
  int pageSize = Math.max(1, Math.min(limit, 200));
  return movements.findAllByOrderByCreatedAtDesc(PageRequest.of(0, pageSize, Sort.by(Sort.Direction.DESC, "id")))
   .stream().map(movement -> new MovementView(movement.getId(), movement.getProductId(),
    movement.getProductSku(), movement.getProductTitle(), movement.getQuantityChange(),
    movement.getStockBefore(), movement.getStockAfter(), movement.getMovementType(),
    movement.getReferenceCode(), movement.getActor(), movement.getNote(), movement.getCreatedAt())).toList();
 }
}
