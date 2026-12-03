package com.app.biketaxi_dispatch.repository;

import com.app.biketaxi_dispatch.model.Rider;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiderRepository extends JpaRepository<Rider, Long> {
}
