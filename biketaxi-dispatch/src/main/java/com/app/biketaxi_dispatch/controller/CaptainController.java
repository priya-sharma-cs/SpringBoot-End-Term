package com.app.biketaxi_dispatch.controller;

import com.app.biketaxi_dispatch.dto.ApiDtos.ApprovalRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.AvailabilityRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainView;
import com.app.biketaxi_dispatch.dto.ApiDtos.EarningsView;
import com.app.biketaxi_dispatch.dto.ApiDtos.LocationRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.OfferView;
import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.service.AdminService;
import com.app.biketaxi_dispatch.service.CaptainService;
import com.app.biketaxi_dispatch.service.RideService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CaptainController {
	private final CaptainService captainService;
	private final RideService rideService;
	private final AdminService adminService;

	public CaptainController(CaptainService captainService, RideService rideService,
			AdminService adminService) {
		this.captainService = captainService;
		this.rideService = rideService;
		this.adminService = adminService;
	}

	@PostMapping("/captains")
	@ResponseStatus(HttpStatus.CREATED)
	public CaptainView register(@Valid @RequestBody CaptainRequest request) {
		return captainService.register(request);
	}

	@GetMapping("/captains")
	public List<CaptainView> list() {
		return captainService.list();
	}

	@PutMapping("/admin/captains/{id}/approve")
	public CaptainView approve(@PathVariable Long id, @Valid @RequestBody ApprovalRequest request) {
		return captainService.approve(id, request);
	}

	@PutMapping("/captains/{id}/availability")
	public CaptainView availability(@PathVariable Long id,
			@Valid @RequestBody AvailabilityRequest request) {
		return captainService.updateAvailability(id, request);
	}

	@PostMapping("/captains/{id}/location")
	public CaptainView location(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
		return captainService.updateLocation(id, request);
	}

	@GetMapping("/captains/nearby")
	public List<CaptainView> nearby(@RequestParam double latitude,
			@RequestParam double longitude,
			@RequestParam(defaultValue = "10") double radiusKm) {
		return captainService.nearby(latitude, longitude, radiusKm);
	}

	@GetMapping("/captains/{id}/offers")
	public List<OfferView> offers(@PathVariable Long id) {
		return rideService.offersForCaptain(id);
	}

	@GetMapping("/captains/{id}/rides/active")
	public com.app.biketaxi_dispatch.dto.ApiDtos.RideView activeRide(@PathVariable Long id) {
		return rideService.activeRide(id);
	}

	@GetMapping("/captains/{id}/earnings")
	public EarningsView earnings(@PathVariable Long id) {
		return adminService.captainEarnings(id);
	}
}
