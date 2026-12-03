package com.app.biketaxi_dispatch.controller;

import com.app.biketaxi_dispatch.dto.ApiDtos.CancelRideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainAction;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideView;
import com.app.biketaxi_dispatch.dto.ApiDtos.StartRideRequest;
import com.app.biketaxi_dispatch.service.RideService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rides")
public class RideController {
	private final RideService rideService;

	public RideController(RideService rideService) {
		this.rideService = rideService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public RideView request(@Valid @RequestBody RideRequest request) {
		return rideService.requestRide(request);
	}

	@GetMapping("/{id}")
	public RideView get(@PathVariable Long id) {
		return rideService.getRide(id);
	}

	@GetMapping("/history")
	public List<RideView> history(@RequestParam(required = false) Long riderId) {
		return rideService.history(riderId);
	}

	@PostMapping("/{id}/accept")
	public RideView accept(@PathVariable Long id, @Valid @RequestBody CaptainAction request) {
		return rideService.accept(id, request);
	}

	@PostMapping("/{id}/reject")
	public RideView reject(@PathVariable Long id, @Valid @RequestBody CaptainAction request) {
		return rideService.reject(id, request);
	}

	@PostMapping("/{id}/arrived")
	public RideView arrived(@PathVariable Long id, @Valid @RequestBody CaptainAction request) {
		return rideService.arrive(id, request);
	}

	@PostMapping("/{id}/start")
	public RideView start(@PathVariable Long id, @Valid @RequestBody StartRideRequest request) {
		return rideService.start(id, request);
	}

	@PostMapping("/{id}/complete")
	public RideView complete(@PathVariable Long id, @Valid @RequestBody CaptainAction request) {
		return rideService.complete(id, request);
	}

	@PostMapping("/{id}/cancel")
	public RideView cancel(@PathVariable Long id, @Valid @RequestBody CancelRideRequest request) {
		return rideService.cancel(id, request);
	}
}
