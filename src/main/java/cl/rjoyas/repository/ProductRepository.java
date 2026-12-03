package cl.rjoyas.repository;
import cl.rjoyas.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface ProductRepository extends JpaRepository<Product,Long> {
 Optional<Product> findBySlug(String slug);
 Optional<Product> findBySku(String sku);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select p from Product p where p.id = :id")
 Optional<Product> findByIdForUpdate(@Param("id") Long id);
}
