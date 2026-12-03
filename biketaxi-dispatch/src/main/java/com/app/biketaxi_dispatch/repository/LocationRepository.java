package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.Location;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<Location, Long> {
	Optional<Location> findFirstByCaptainIdOrderByCreatedAtDesc(Long captainId);
}
