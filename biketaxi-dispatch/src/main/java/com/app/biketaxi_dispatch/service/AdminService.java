package com.app.biketaxi_dispatch.service;

import com.app.biketaxi_dispatch.dto.ApiDtos.AdminDashboard;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainView;
import com.app.biketaxi_dispatch.dto.ApiDtos.EarningsView;
import com.app.biketaxi_dispatch.dto.ApiDtos.LedgerView;
import com.app.biketaxi_dispatch.model.Captain;
import com.app.biketaxi_dispatch.model.CaptainStatus;
import com.app.biketaxi_dispatch.model.RideStatus;
import com.app.biketaxi_dispatch.repository.CaptainRepository;
import com.app.biketaxi_dispatch.repository.LedgerEntryRepository;
import com.app.biketaxi_dispatch.repository.RideRepository;
import com.app.biketaxi_dispatch.repository.RiderRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
	private final RiderRepository riderRepository;
	private final CaptainRepository captainRepository;
	private final RideRepository rideRepository;
	private final LedgerEntryRepository ledgerRepository;

	public AdminService(RiderRepository riderRepository, CaptainRepository captainRepository,
			RideRepository rideRepository, LedgerEntryRepository ledgerRepository) {
		this.riderRepository = riderRepository;
		this.captainRepository = captainRepository;
		this.rideRepository = rideRepository;
		this.ledgerRepository = ledgerRepository;
	}

	@Transactional(readOnly = true)
	public AdminDashboard dashboard() {
		long activeRides = rideRepository.countByStatus(RideStatus.REQUESTED)
				+ rideRepository.countByStatus(RideStatus.SEARCHING)
				+ rideRepository.countByStatus(RideStatus.ASSIGNED)
				+ rideRepository.countByStatus(RideStatus.ARRIVED)
				+ rideRepository.countByStatus(RideStatus.IN_PROGRESS);
		return new AdminDashboard(riderRepository.count(), captainRepository.count(),
				captainRepository.findAll().stream()
						.filter(captain -> captain.getStatus() == CaptainStatus.PENDING).count(),
				activeRides, rideRepository.countByStatus(RideStatus.COMPLETED),
				ledgerRepository.totalEarnings());
	}

	@Transactional(readOnly = true)
	public EarningsView captainEarnings(Long captainId) {
		Captain captain = captainRepository.findById(captainId)
				.orElseThrow(() -> new EntityNotFoundException("Captain not found"));
		List<LedgerView> transactions = ledgerRepository.findByCaptainIdOrderByCreatedAtDesc(captainId)
				.stream().map(entry -> new LedgerView(entry.getId(), entry.getRide().getId(),
						entry.getAmount(), entry.getCreatedAt())).toList();
		return new EarningsView(captain.getId(), captain.getName(),
				ledgerRepository.earningsForCaptain(captainId), transactions);
	}

	@Transactional(readOnly = true)
	public List<CaptainView> earnings() {
		return captainRepository.findAll().stream()
				.map(captain -> new CaptainView(captain.getId(), captain.getName(), captain.getPhone(),
						captain.getVehicleNumber(), captain.getStatus(), captain.getAvailability(),
						ledgerRepository.earningsForCaptain(captain.getId()), null, null,
						captain.getCreatedAt()))
				.toList();
	}
}
