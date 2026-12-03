package cl.rjoyas.repository;

import cl.rjoyas.entity.CommuneShippingRate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CommuneShippingRateRepository extends JpaRepository<CommuneShippingRate,Long> {
 List<CommuneShippingRate> findAllByOrderByRegionAscCommuneAsc();
 Optional<CommuneShippingRate> findByRegionIgnoreCaseAndCommuneIgnoreCase(String region,String commune);
}
