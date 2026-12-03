package com.app.biketaxi_dispatch.service;

import com.app.biketaxi_dispatch.dto.ApiDtos.RiderRequest;
import com.app.biketaxi_dispatch.dto.ApiDtos.RiderView;
import com.app.biketaxi_dispatch.model.Rider;
import com.app.biketaxi_dispatch.repository.RiderRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiderService {
	private final RiderRepository riderRepository;

	public RiderService(RiderRepository riderRepository) {
		this.riderRepository = riderRepository;
	}

	@Transactional
	public RiderView register(RiderRequest request) {
		return toView(riderRepository.save(new Rider(request.name().trim(),
				request.email().trim().toLowerCase(), request.phone().trim())));
	}

	@Transactional(readOnly = true)
	public List<RiderView> list() {
		return riderRepository.findAll().stream().map(RiderService::toView).toList();
	}

	public static RiderView toView(Rider rider) {
		return new RiderView(rider.getId(), rider.getName(), rider.getEmail(),
				rider.getPhone(), rider.getCreatedAt());
	}
}
