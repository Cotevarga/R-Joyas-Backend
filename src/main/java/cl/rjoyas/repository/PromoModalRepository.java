package cl.rjoyas.repository;

import cl.rjoyas.entity.PromoModal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PromoModalRepository extends JpaRepository<PromoModal, Long> {
 List<PromoModal> findByActiveTrueOrderByIdAsc();
 List<PromoModal> findAllByOrderByIdAsc();
}
