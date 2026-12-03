package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.DispatchOffer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispatchOfferRepository extends JpaRepository<DispatchOffer, Long> {
	List<DispatchOffer> findByCaptainIdAndStatusOrderByCreatedAtDesc(Long captainId,
			com.app.biketaxi_dispatch.model.OfferStatus status);
	Optional<DispatchOffer> findByRideIdAndCaptainId(Long rideId, Long captainId);
	List<DispatchOffer> findByRideId(Long rideId);
}
