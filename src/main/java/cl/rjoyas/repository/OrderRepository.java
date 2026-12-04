package cl.rjoyas.repository;
import cl.rjoyas.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;
import java.time.LocalDateTime;
public interface OrderRepository extends JpaRepository<PurchaseOrder,Long> {
 Optional<PurchaseOrder> findBySaleCode(String saleCode);
 Optional<PurchaseOrder> findByReceiptToken(String receiptToken);
 Optional<PurchaseOrder> findByFlowToken(String flowToken);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select p from PurchaseOrder p where p.saleCode = :saleCode")
 Optional<PurchaseOrder> findBySaleCodeForUpdate(@Param("saleCode") String saleCode);
 @Query("select coalesce(sum(line.quantity), 0) from OrderLine line join line.order purchaseOrder " +
  "where line.product.id = :productId and purchaseOrder.status = 'pendiente_pago' " +
  "and purchaseOrder.reservationExpiresAt > :now")
 Long reservedQuantity(@Param("productId") Long productId, @Param("now") LocalDateTime now);
 @Query("select coalesce(sum(line.quantity), 0) from OrderLine line join line.order purchaseOrder " +
  "where line.product.id = :productId and purchaseOrder.status = 'pendiente_pago' " +
  "and purchaseOrder.reservationExpiresAt > :now and purchaseOrder.id <> :excludedOrderId")
 Long reservedQuantityExcludingOrder(@Param("productId") Long productId, @Param("now") LocalDateTime now,
                                     @Param("excludedOrderId") Long excludedOrderId);
 List<PurchaseOrder> findAllByStatusAndReservationExpiresAtLessThanEqual(String status, LocalDateTime time);
}
