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
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rides")
public class Ride {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "rider_id", nullable = false)
	private Rider rider;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "captain_id")
	private Captain captain;

	@Column(nullable = false)
	private String pickup;

	@Column(nullable = false)
	private String destination;

	@Column(name = "pickup_latitude", nullable = false)
	private double pickupLatitude;

	@Column(name = "pickup_longitude", nullable = false)
	private double pickupLongitude;

	@Column(name = "destination_latitude", nullable = false)
	private double destinationLatitude;

	@Column(name = "destination_longitude", nullable = false)
	private double destinationLongitude;

	@Column(nullable = false, precision = 8, scale = 2)
	private BigDecimal distanceKm;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal fare;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RideStatus status = RideStatus.REQUESTED;

	@Column(length = 4)
	private String otp;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column
	private Instant completedAt;

	protected Ride() {
	}

	public Ride(Rider rider, String pickup, String destination, double pickupLatitude,
			double pickupLongitude, double destinationLatitude, double destinationLongitude,
			BigDecimal distanceKm, BigDecimal fare) {
		this.rider = rider;
		this.pickup = pickup;
		this.destination = destination;
		this.pickupLatitude = pickupLatitude;
		this.pickupLongitude = pickupLongitude;
		this.destinationLatitude = destinationLatitude;
		this.destinationLongitude = destinationLongitude;
		this.distanceKm = distanceKm;
		this.fare = fare;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); }

	public Long getId() { return id; }
	public Rider getRider() { return rider; }
	public Captain getCaptain() { return captain; }
	public String getPickup() { return pickup; }
	public String getDestination() { return destination; }
	public double getPickupLatitude() { return pickupLatitude; }
	public double getPickupLongitude() { return pickupLongitude; }
	public double getDestinationLatitude() { return destinationLatitude; }
	public double getDestinationLongitude() { return destinationLongitude; }
	public BigDecimal getDistanceKm() { return distanceKm; }
	public BigDecimal getFare() { return fare; }
	public RideStatus getStatus() { return status; }
	public String getOtp() { return otp; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getCompletedAt() { return completedAt; }

	public void search() { status = RideStatus.SEARCHING; }
	public void assign(Captain captain, String otp) {
		this.captain = captain;
		this.otp = otp;
		status = RideStatus.ASSIGNED;
	}
	public void arrive() { status = RideStatus.ARRIVED; }
	public void start() { status = RideStatus.IN_PROGRESS; }
	public void complete() { status = RideStatus.COMPLETED; completedAt = Instant.now(); }
	public void cancel() { status = RideStatus.CANCELLED; }
}
