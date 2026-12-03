package com.app.biketaxi_dispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "captains", uniqueConstraints = {
		@UniqueConstraint(columnNames = "phone"),
		@UniqueConstraint(columnNames = "vehicle_number")
})
public class Captain {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String phone;

	@Column(name = "vehicle_number", nullable = false)
	private String vehicleNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CaptainStatus status = CaptainStatus.PENDING;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private AvailabilityStatus availability = AvailabilityStatus.OFFLINE;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal earnings = BigDecimal.ZERO;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected Captain() {
	}

	public Captain(String name, String phone, String vehicleNumber) {
		this.name = name;
		this.phone = phone;
		this.vehicleNumber = vehicleNumber;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getPhone() { return phone; }
	public String getVehicleNumber() { return vehicleNumber; }
	public CaptainStatus getStatus() { return status; }
	public AvailabilityStatus getAvailability() { return availability; }
	public BigDecimal getEarnings() { return earnings; }
	public Instant getCreatedAt() { return createdAt; }

	public void setStatus(CaptainStatus status) { this.status = status; }
	public void setAvailability(AvailabilityStatus availability) { this.availability = availability; }
	public void addEarnings(BigDecimal amount) { this.earnings = earnings.add(amount); }
}
