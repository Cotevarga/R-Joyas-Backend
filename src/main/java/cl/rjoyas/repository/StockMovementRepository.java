package cl.rjoyas.repository;

import cl.rjoyas.entity.StockMovement;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
 List<StockMovement> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
