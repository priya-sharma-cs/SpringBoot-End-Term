package com.app.biketaxi_dispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "captain_locations")
public class Location {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "captain_id", nullable = false)
	private Captain captain;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected Location() {
	}

	public Location(Captain captain, double latitude, double longitude) {
		this.captain = captain;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); }

	public Long getId() { return id; }
	public Captain getCaptain() { return captain; }
	public double getLatitude() { return latitude; }
	public double getLongitude() { return longitude; }
	public Instant getCreatedAt() { return createdAt; }
}
