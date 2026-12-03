package com.app.biketaxi_dispatch.controller;

import com.app.biketaxi_dispatch.dto.ApiDtos.RiderRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RiderView;
import com.app.biketaxi_dispatch.service.RiderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/riders")
public class RiderController {
	private final RiderService riderService;

	public RiderController(RiderService riderService) {
		this.riderService = riderService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public RiderView register(@Valid @RequestBody RiderRequest request) {
		return riderService.register(request);
	}

	@GetMapping
	public List<RiderView> list() {
		return riderService.list();
	}
}
