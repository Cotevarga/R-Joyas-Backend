package cl.rjoyas.repository;

import cl.rjoyas.entity.HeroSlide;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HeroSlideRepository extends JpaRepository<HeroSlide, Long> {
 List<HeroSlide> findByActiveTrueOrderBySortOrderAscIdAsc();
 List<HeroSlide> findAllByOrderBySortOrderAscIdAsc();
}
