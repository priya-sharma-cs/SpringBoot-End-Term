package com.app.biketaxi_dispatch.service;

import com.app.biketaxi_dispatch.dto.ApiDtos.CancelRideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainAction;
import com.app.biketaxi_dispatch.dto.ApiDtos.OfferView;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideView;
import com.app.biketaxi_dispatch.dto.ApiDtos.StartRideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.FareEstimate;
import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.model.Captain;
import com.app.biketaxi_dispatch.model.CaptainStatus;
import com.app.biketaxi_dispatch.model.DispatchOffer;
import com.app.biketaxi_dispatch.model.LedgerEntry;
import com.app.biketaxi_dispatch.model.OfferStatus;
import com.app.biketaxi_dispatch.model.Ride;
import com.app.biketaxi_dispatch.model.RideStatus;
import com.app.biketaxi_dispatch.model.Rider;
import com.app.biketaxi_dispatch.repository.DispatchOfferRepository;
import com.app.biketaxi_dispatch.repository.LedgerEntryRepository;
import com.app.biketaxi_dispatch.repository.RideRepository;
import com.app.biketaxi_dispatch.repository.RiderRepository;
import jakarta.persistence.EntityNotFoundException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideService {
	private static final double CAPTAIN_SEARCH_RADIUS_KM = 15.0;
	private static final SecureRandom RANDOM = new SecureRandom();
	private final RideRepository rideRepository;
	private final RiderRepository riderRepository;
	private final CaptainService captainService;
	private final FareService fareService;
	private final DispatchOfferRepository offerRepository;
	private final LedgerEntryRepository ledgerRepository;

	public RideService(RideRepository rideRepository, RiderRepository riderRepository,
			CaptainService captainService, FareService fareService,
			DispatchOfferRepository offerRepository, LedgerEntryRepository ledgerRepository) {
		this.rideRepository = rideRepository;
		this.riderRepository = riderRepository;
		this.captainService = captainService;
		this.fareService = fareService;
		this.offerRepository = offerRepository;
		this.ledgerRepository = ledgerRepository;
	}

	@Transactional
	public RideView requestRide(RideRequest request) {
		Rider rider = riderRepository.findById(request.riderId())
				.orElseThrow(() -> new EntityNotFoundException("Rider not found"));
		FareEstimate estimate = fareService.estimate(request.pickupLatitude(), request.pickupLongitude(),
				request.destinationLatitude(), request.destinationLongitude());
		Ride ride = new Ride(rider, request.pickup().trim(), request.destination().trim(),
				request.pickupLatitude(), request.pickupLongitude(), request.destinationLatitude(),
				request.destinationLongitude(), estimate.distanceKm(), estimate.fare());
		ride.search();
		ride = rideRepository.save(ride);

		Instant expiry = Instant.now().plus(2, ChronoUnit.MINUTES);
		List<Captain> nearbyCaptains = captainService.nearbyAvailable(request.pickupLatitude(),
				request.pickupLongitude(), CAPTAIN_SEARCH_RADIUS_KM);
		for (Captain captain : nearbyCaptains) {
			offerRepository.save(new DispatchOffer(ride, captain, expiry));
		}
		return toView(ride);
	}

	@Transactional(readOnly = true)
	public RideView getRide(Long rideId) {
		return toView(findRide(rideId));
	}

	@Transactional(readOnly = true)
	public List<RideView> history(Long riderId) {
		List<Ride> rides = riderId == null ? rideRepository.findAllByOrderByCreatedAtDesc()
				: rideRepository.findByRiderIdOrderByCreatedAtDesc(riderId);
		return rides.stream().map(RideService::toView).toList();
	}

	@Transactional
	public RideView accept(Long rideId, CaptainAction request) {
		Ride ride = lockRide(rideId);
		if (ride.getStatus() != RideStatus.SEARCHING) {
			throw new IllegalStateException("This ride is no longer available");
		}
		Captain captain = captainService.getCaptainForUpdate(request.captainId());
		if (captain.getStatus() != CaptainStatus.APPROVED
				|| captain.getAvailability() != AvailabilityStatus.AVAILABLE) {
			throw new IllegalStateException("Captain must be approved and available");
		}
		DispatchOffer offer = offerRepository.findByRideIdAndCaptainId(rideId, captain.getId())
				.orElseThrow(() -> new IllegalStateException("No offer exists for this captain"));
		if (offer.getStatus() != OfferStatus.PENDING || offer.getExpiresAt().isBefore(Instant.now())) {
			throw new IllegalStateException("This offer has expired or was already handled");
		}

		offer.setStatus(OfferStatus.ACCEPTED);
		for (DispatchOffer otherOffer : offerRepository.findByRideId(rideId)) {
			if (!otherOffer.getId().equals(offer.getId()) && otherOffer.getStatus() == OfferStatus.PENDING) {
				otherOffer.setStatus(OfferStatus.REJECTED);
			}
		}
		captain.setAvailability(AvailabilityStatus.BUSY);
		ride.assign(captain, String.format("%04d", RANDOM.nextInt(10_000)));
		return toView(rideRepository.save(ride));
	}

	@Transactional
	public RideView reject(Long rideId, CaptainAction request) {
		Ride ride = lockRide(rideId);
		if (ride.getStatus() != RideStatus.SEARCHING) {
			throw new IllegalStateException("This ride is no longer available");
		}
		DispatchOffer offer = offerRepository.findByRideIdAndCaptainId(rideId, request.captainId())
				.orElseThrow(() -> new IllegalStateException("No offer exists for this captain"));
		if (offer.getStatus() == OfferStatus.PENDING) {
			offer.setStatus(OfferStatus.REJECTED);
		}
		return toView(ride);
	}

	@Transactional(readOnly = true)
	public List<OfferView> offersForCaptain(Long captainId) {
		return offerRepository.findByCaptainIdAndStatusOrderByCreatedAtDesc(captainId, OfferStatus.PENDING)
				.stream().filter(offer -> offer.getExpiresAt().isAfter(Instant.now()))
				.map(offer -> new OfferView(offer.getId(), offer.getRide().getId(),
						offer.getStatus(), offer.getExpiresAt(), offer.getRide().getPickup(),
						offer.getRide().getDestination(), offer.getRide().getFare(),
						offer.getRide().getDistanceKm())).toList();
	}

	@Transactional(readOnly = true)
	public RideView activeRide(Long captainId) {
		List<Ride> activeRides = rideRepository.findByCaptainIdAndStatusInOrderByCreatedAtDesc(
				captainId, List.of(RideStatus.ASSIGNED, RideStatus.ARRIVED, RideStatus.IN_PROGRESS));
		return activeRides.isEmpty() ? null : toView(activeRides.getFirst());
	}

	@Transactional
	public RideView arrive(Long rideId, CaptainAction request) {
		Ride ride = lockRide(rideId);
		requireAssignedCaptain(ride, request.captainId());
		if (ride.getStatus() != RideStatus.ASSIGNED) {
			throw new IllegalStateException("Ride must be assigned before arrival");
		}
		ride.arrive();
		return toView(rideRepository.save(ride));
	}

	@Transactional
	public RideView start(Long rideId, StartRideRequest request) {
		Ride ride = lockRide(rideId);
		requireAssignedCaptain(ride, request.captainId());
		if (ride.getStatus() != RideStatus.ASSIGNED && ride.getStatus() != RideStatus.ARRIVED) {
			throw new IllegalStateException("Ride is not ready to start");
		}
		if (!ride.getOtp().equals(request.otp())) {
			throw new IllegalArgumentException("Incorrect ride OTP");
		}
		ride.start();
		return toView(rideRepository.save(ride));
	}

	@Transactional
	public RideView complete(Long rideId, CaptainAction request) {
		Ride ride = lockRide(rideId);
		if (ride.getStatus() == RideStatus.COMPLETED) {
			requireAssignedCaptain(ride, request.captainId());
			return toView(ride);
		}
		requireAssignedCaptain(ride, request.captainId());
		if (ride.getStatus() != RideStatus.IN_PROGRESS) {
			throw new IllegalStateException("Only an in-progress ride can be completed");
		}
		Captain captain = captainService.getCaptainForUpdate(request.captainId());
		if (!ledgerRepository.existsByRideId(rideId)) {
			ledgerRepository.save(new LedgerEntry(captain, ride, ride.getFare()));
			captain.addEarnings(ride.getFare());
		}
		ride.complete();
		captain.setAvailability(AvailabilityStatus.AVAILABLE);
		return toView(rideRepository.save(ride));
	}

	@Transactional
	public RideView cancel(Long rideId, CancelRideRequest request) {
		Ride ride = lockRide(rideId);
		if (!ride.getRider().getId().equals(request.riderId())) {
			throw new IllegalArgumentException("Only the requesting rider can cancel this ride");
		}
		if (ride.getStatus() == RideStatus.COMPLETED || ride.getStatus() == RideStatus.IN_PROGRESS) {
			throw new IllegalStateException("A started or completed ride cannot be cancelled");
		}
		if (ride.getCaptain() != null) {
			Captain captain = captainService.getCaptainForUpdate(ride.getCaptain().getId());
			captain.setAvailability(AvailabilityStatus.AVAILABLE);
		}
		ride.cancel();
		offerRepository.findByRideId(rideId).forEach(offer -> {
			if (offer.getStatus() == OfferStatus.PENDING) {
				offer.setStatus(OfferStatus.REJECTED);
			}
		});
		return toView(rideRepository.save(ride));
	}

	@Transactional(readOnly = true)
	public List<RideView> adminRides() {
		return rideRepository.findAllByOrderByCreatedAtDesc().stream().map(RideService::toView).toList();
	}

	private Ride findRide(Long rideId) {
		return rideRepository.findById(rideId)
				.orElseThrow(() -> new EntityNotFoundException("Ride not found"));
	}

	private Ride lockRide(Long rideId) {
		return rideRepository.findByIdForUpdate(rideId)
				.orElseThrow(() -> new EntityNotFoundException("Ride not found"));
	}

	private void requireAssignedCaptain(Ride ride, Long captainId) {
		if (ride.getCaptain() == null || !ride.getCaptain().getId().equals(captainId)) {
			throw new IllegalArgumentException("This captain is not assigned to the ride");
		}
	}

	public static RideView toView(Ride ride) {
		return new RideView(ride.getId(), ride.getRider().getId(), ride.getRider().getName(),
				ride.getCaptain() == null ? null : ride.getCaptain().getId(),
				ride.getCaptain() == null ? null : ride.getCaptain().getName(),
				ride.getPickup(), ride.getDestination(), ride.getPickupLatitude(), ride.getPickupLongitude(),
				ride.getDestinationLatitude(), ride.getDestinationLongitude(), ride.getDistanceKm(),
				ride.getFare(), ride.getStatus(), ride.getOtp(), ride.getCreatedAt(), ride.getCompletedAt());
	}
}
