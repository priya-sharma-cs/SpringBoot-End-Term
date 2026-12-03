package com.app.biketaxi_dispatch.service;

import com.app.biketaxi_dispatch.dto.ApiDtos.ApprovalRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.AvailabilityRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainView;
import com.app.biketaxi_dispatch.dto.ApiDtos.LocationRequest;
import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.model.Captain;
import com.app.biketaxi_dispatch.model.CaptainStatus;
import com.app.biketaxi_dispatch.model.Location;
import com.app.biketaxi_dispatch.repository.CaptainRepository;
import com.app.biketaxi_dispatch.repository.LocationRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaptainService {
	private final CaptainRepository captainRepository;
	private final LocationRepository locationRepository;

	public CaptainService(CaptainRepository captainRepository, LocationRepository locationRepository) {
		this.captainRepository = captainRepository;
		this.locationRepository = locationRepository;
	}

	@Transactional
	public CaptainView register(CaptainRequest request) {
		Captain captain = captainRepository.save(new Captain(request.name().trim(),
				request.phone().trim(), request.vehicleNumber().trim()));
		return toView(captain, null);
	}

	@Transactional(readOnly = true)
	public List<CaptainView> list() {
		return captainRepository.findAll().stream().map(captain -> toView(captain,
				locationRepository.findFirstByCaptainIdOrderByCreatedAtDesc(captain.getId()).orElse(null)))
				.toList();
	}

	@Transactional
	public CaptainView approve(Long captainId, ApprovalRequest request) {
		Captain captain = captainRepository.findById(captainId)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
		if (captain.getStatus() == CaptainStatus.REJECTED && request.approved()) {
			throw new IllegalStateException("A rejected captain cannot be approved");
		}
		captain.setStatus(request.approved() ? CaptainStatus.APPROVED : CaptainStatus.REJECTED);
		if (!request.approved()) {
			captain.setAvailability(AvailabilityStatus.OFFLINE);
		}
		return toView(captainRepository.save(captain), null);
	}

	@Transactional
	public CaptainView updateAvailability(Long captainId, AvailabilityRequest request) {
		Captain captain = captainRepository.findById(captainId)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
		if (captain.getStatus() != CaptainStatus.APPROVED) {
			throw new IllegalStateException("Only approved captains can change availability");
		}
		captain.setAvailability(request.availability());
		return toView(captainRepository.save(captain),
				locationRepository.findFirstByCaptainIdOrderByCreatedAtDesc(captainId).orElse(null));
	}

	@Transactional
	public CaptainView updateLocation(Long captainId, LocationRequest request) {
		Captain captain = captainRepository.findById(captainId)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
		Location location = locationRepository.save(new Location(captain,
				request.latitude(), request.longitude()));
		return toView(captain, location);
	}

	@Transactional(readOnly = true)
	public List<CaptainView> nearby(double latitude, double longitude, double radiusKm) {
		if (radiusKm <= 0 || radiusKm > 100) {
			throw new IllegalArgumentException("radiusKm must be between 0 and 100");
		}
		return captainRepository.findByStatusAndAvailability(CaptainStatus.APPROVED,
				AvailabilityStatus.AVAILABLE).stream()
				.map(captain -> new CaptainWithLocation(captain,
						locationRepository.findFirstByCaptainIdOrderByCreatedAtDesc(captain.getId()).orElse(null)))
				.filter(item -> item.location() != null)
				.filter(item -> GeoUtils.distanceKm(latitude, longitude, item.location().getLatitude(),
						item.location().getLongitude()) <= radiusKm)
				.sorted(Comparator.comparingDouble(item -> GeoUtils.distanceKm(latitude, longitude,
						item.location().getLatitude(), item.location().getLongitude())))
				.map(item -> toView(item.captain(), item.location())).toList();
	}

	@Transactional(readOnly = true)
	public Captain getCaptain(Long id) {
		return captainRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
	}

	@Transactional
	public Captain getCaptainForUpdate(Long id) {
		return captainRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
	}

	public List<Captain> nearbyAvailable(double latitude, double longitude, double radiusKm) {
		return nearby(latitude, longitude, radiusKm).stream().map(view -> getCaptain(view.id())).toList();
	}

	public static CaptainView toView(Captain captain, Location location) {
		return new CaptainView(captain.getId(), captain.getName(), captain.getPhone(),
				captain.getVehicleNumber(), captain.getStatus(), captain.getAvailability(),
				captain.getEarnings(), location == null ? null : location.getLatitude(),
				location == null ? null : location.getLongitude(), captain.getCreatedAt());
	}

	private record CaptainWithLocation(Captain captain, Location location) {
	}
}
