package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.model.Captain;
import com.app.biketaxi_dispatch.model.CaptainStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaptainRepository extends JpaRepository<Captain, Long> {
	List<Captain> findByStatusAndAvailability(CaptainStatus status, AvailabilityStatus availability);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Captain c where c.id = :id")
	Optional<Captain> findByIdForUpdate(@Param("id") Long id);
}
