package cl.rjoyas.repository;

import cl.rjoyas.entity.CreditNoteLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CreditNoteLineRepository extends JpaRepository<CreditNoteLine,Long> {
 @Query("select coalesce(sum(line.quantity),0) from CreditNoteLine line where line.orderLine.id = :orderLineId")
 Long returnedQuantity(@Param("orderLineId") Long orderLineId);
 @Query("select coalesce(sum(line.subtotal),0) from CreditNoteLine line where line.orderLine.id = :orderLineId")
 java.math.BigDecimal refundedAmount(@Param("orderLineId") Long orderLineId);
}
