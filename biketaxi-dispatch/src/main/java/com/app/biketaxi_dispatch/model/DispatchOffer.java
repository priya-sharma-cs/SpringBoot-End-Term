package com.app.biketaxi_dispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "dispatch_offers", uniqueConstraints = {
		@UniqueConstraint(columnNames = {"ride_id", "captain_id"})
})
public class DispatchOffer {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ride_id", nullable = false)
	private Ride ride;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "captain_id", nullable = false)
	private Captain captain;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private OfferStatus status = OfferStatus.PENDING;

	@Column(nullable = false)
	private Instant expiresAt;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected DispatchOffer() {
	}

	public DispatchOffer(Ride ride, Captain captain, Instant expiresAt) {
		this.ride = ride;
		this.captain = captain;
		this.expiresAt = expiresAt;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); }

	public Long getId() { return id; }
	public Ride getRide() { return ride; }
	public Captain getCaptain() { return captain; }
	public OfferStatus getStatus() { return status; }
	public Instant getExpiresAt() { return expiresAt; }
	public Instant getCreatedAt() { return createdAt; }
	public void setStatus(OfferStatus status) { this.status = status; }
}
