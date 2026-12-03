package com.app.biketaxi_dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.app.biketaxi_dispatch.dto.ApiDtos.ApprovalRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.AvailabilityRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainAction;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainView;
import com.app.biketaxi_dispatch.dto.ApiDtos.LocationRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideView;
import com.app.biketaxi_dispatch.dto.ApiDtos.RiderRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RiderView;
import com.app.biketaxi_dispatch.dto.ApiDtos.StartRideRequest;
import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.repository.CaptainRepository;
import com.app.biketaxi_dispatch.repository.LedgerEntryRepository;
import com.app.biketaxi_dispatch.service.AdminService;
import com.app.biketaxi_dispatch.service.CaptainService;
import com.app.biketaxi_dispatch.service.RideService;
import com.app.biketaxi_dispatch.service.RiderService;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.fare.osrm-enabled=false")
class RideLifecycleIntegrationTest {
	@Autowired
	private RiderService riderService;

	@Autowired
	private CaptainService captainService;

	@Autowired
	private RideService rideService;

	@Autowired
	private AdminService adminService;

	@Autowired
	private LedgerEntryRepository ledgerRepository;

	@Autowired
	private CaptainRepository captainRepository;

	@Test
	void onlyOneNearbyCaptainCanAcceptAndCompletionSettlesOnce() throws Exception {
		String suffix = Long.toString(System.nanoTime());
		RiderView rider = riderService.register(new RiderRequest("Demo Rider", "rider" + suffix + "@test.dev",
				"7" + suffix.substring(suffix.length() - 9)));
		CaptainView first = readyCaptain("Captain One", "8" + suffix.substring(suffix.length() - 9), "KA01A" + suffix.substring(suffix.length() - 4));
		CaptainView second = readyCaptain("Captain Two", "9" + suffix.substring(suffix.length() - 9), "KA02B" + suffix.substring(suffix.length() - 4));

		RideView requested = rideService.requestRide(new RideRequest(rider.id(), "Pickup", "Destination",
				12.9716, 77.5946, 12.9352, 77.6245));
		assertEquals("SEARCHING", requested.status().name());
		assertTrue(requested.distanceKm().signum() > 0);
		assertEquals(requested.distanceKm().multiply(new java.math.BigDecimal("12.00"))
				.add(new java.math.BigDecimal("30.00")), requested.fare());
		assertEquals(1, rideService.offersForCaptain(first.id()).size());
		assertEquals(1, rideService.offersForCaptain(second.id()).size());

		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Boolean> firstResult = executor.submit(() -> tryAccept(start, requested.id(), first.id()));
			Future<Boolean> secondResult = executor.submit(() -> tryAccept(start, requested.id(), second.id()));
			start.countDown();
			assertNotEquals(firstResult.get(), secondResult.get(),
					"Exactly one concurrent captain should win the ride");
		} finally {
			executor.shutdownNow();
		}

		RideView assigned = rideService.getRide(requested.id());
		assertNotNull(assigned.captainId());
		assertNotNull(assigned.otp());
		Long winner = assigned.captainId();
		Long loser = winner.equals(first.id()) ? second.id() : first.id();
		assertThrows(IllegalStateException.class,
				() -> rideService.accept(requested.id(), new CaptainAction(loser)));

		assertThrows(IllegalArgumentException.class, () -> rideService.start(requested.id(),
				new StartRideRequest(winner, "0000".equals(assigned.otp()) ? "0001" : "0000")));
		RideView started = rideService.start(requested.id(), new StartRideRequest(winner, assigned.otp()));
		assertEquals("IN_PROGRESS", started.status().name());
		RideView completed = rideService.complete(requested.id(), new CaptainAction(winner));
		RideView persistedCompletion = rideService.getRide(requested.id());
		RideView repeatedCompletion = rideService.complete(requested.id(), new CaptainAction(winner));
		assertEquals("COMPLETED", completed.status().name());
		assertEquals(persistedCompletion.completedAt(), repeatedCompletion.completedAt());
		assertEquals(1, ledgerRepository.findByCaptainIdOrderByCreatedAtDesc(winner).stream()
				.filter(entry -> entry.getRide().getId().equals(requested.id())).count());
		assertEquals(completed.fare(), adminService.captainEarnings(winner).total());
		assertEquals(AvailabilityStatus.AVAILABLE,
				captainRepository.findById(winner).orElseThrow().getAvailability());
	}

	private CaptainView readyCaptain(String name, String phone, String vehicle) {
		CaptainView captain = captainService.register(new CaptainRequest(name, phone, vehicle));
		captainService.approve(captain.id(), new ApprovalRequest(true));
		captainService.updateLocation(captain.id(), new LocationRequest(12.9716, 77.5946));
		return captainService.updateAvailability(captain.id(),
				new AvailabilityRequest(AvailabilityStatus.AVAILABLE));
	}

	private boolean tryAccept(CountDownLatch start, Long rideId, Long captainId) throws Exception {
		start.await();
		try {
			rideService.accept(rideId, new CaptainAction(captainId));
			return true;
		} catch (IllegalStateException exception) {
			return false;
		}
	}
}
