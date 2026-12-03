package com.app.biketaxi_dispatch.controller;

import com.app.biketaxi_dispatch.dto.ApiDtos.FareEstimate;
import com.app.biketaxi_dispatch.dto.ApiDtos.FareRequest;
import com.app.biketaxi_dispatch.service.FareService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fares")
public class FareController {
	private final FareService fareService;

	public FareController(FareService fareService) {
		this.fareService = fareService;
	}

	@PostMapping("/estimate")
	public FareEstimate estimate(@Valid @RequestBody FareRequest request) {
		return fareService.estimate(request.pickupLatitude(), request.pickupLongitude(),
				request.destinationLatitude(), request.destinationLongitude());
	}
}
