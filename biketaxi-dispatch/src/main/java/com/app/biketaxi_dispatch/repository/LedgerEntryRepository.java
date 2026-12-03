package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.LedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
	List<LedgerEntry> findByCaptainIdOrderByCreatedAtDesc(Long captainId);
	boolean existsByRideId(Long rideId);

	@Query("select coalesce(sum(e.amount), 0) from LedgerEntry e")
	BigDecimal totalEarnings();

	@Query("select coalesce(sum(e.amount), 0) from LedgerEntry e where e.captain.id = :captainId")
	BigDecimal earningsForCaptain(@Param("captainId") Long captainId);
}
