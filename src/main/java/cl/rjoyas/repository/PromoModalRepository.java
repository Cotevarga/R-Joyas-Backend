package cl.rjoyas.repository;

import cl.rjoyas.entity.PromoModal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PromoModalRepository extends JpaRepository<PromoModal, Long> {
 List<PromoModal> findByActiveTrueOrderByIdAsc();
 List<PromoModal> findAllByOrderByIdAsc();
 @Query("select coalesce(max(modal.id), 0) from PromoModal modal")
 long findHighestId();
}
