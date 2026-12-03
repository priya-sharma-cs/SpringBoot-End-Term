package com.app.biketaxi_dispatch.controller;

import com.app.biketaxi_dispatch.dto.ApiDtos.AdminDashboard;
import com.app.biketaxi_dispatch.dto.ApiDtos.CaptainView;
import com.app.biketaxi_dispatch.dto.ApiDtos.RideView;
import com.app.biketaxi_dispatch.service.AdminService;
import com.app.biketaxi_dispatch.service.RideService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
    


@RestController
@RequestMapping("/api/admin")
public class AdminController {
	private final AdminService adminService;
	private final RideService rideService;

	public AdminController(AdminService adminService, RideService rideService) {
		this.adminService = adminService;
		this.rideService = rideService;
	}

	@GetMapping("/dashboard")
	public AdminDashboard dashboard() {
		return adminService.dashboard();
	}

	@GetMapping("/rides")
	public List<RideView> rides() {
		return rideService.adminRides();
	}

	@GetMapping("/earnings")
	public List<CaptainView> earnings() {
		return adminService.earnings();
	}
}
