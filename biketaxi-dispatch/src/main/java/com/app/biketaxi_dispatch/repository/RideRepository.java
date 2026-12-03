package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.Ride;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideRepository extends JpaRepository<Ride, Long> {
	List<Ride> findByRiderIdOrderByCreatedAtDesc(Long riderId);
	List<Ride> findAllByOrderByCreatedAtDesc();
	List<Ride> findByCaptainIdAndStatusInOrderByCreatedAtDesc(Long captainId,
			Collection<com.app.biketaxi_dispatch.model.RideStatus> statuses);
	long countByStatus(com.app.biketaxi_dispatch.model.RideStatus status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from Ride r where r.id = :id")
	Optional<Ride> findByIdForUpdate(@Param("id") Long id);
}
