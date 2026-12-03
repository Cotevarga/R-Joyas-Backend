package cl.rjoyas.repository;
import cl.rjoyas.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface OrderRepository extends JpaRepository<PurchaseOrder,Long> {
 Optional<PurchaseOrder> findBySaleCode(String saleCode);
 Optional<PurchaseOrder> findByFlowToken(String flowToken);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select p from PurchaseOrder p where p.saleCode = :saleCode")
 Optional<PurchaseOrder> findBySaleCodeForUpdate(@Param("saleCode") String saleCode);
}
