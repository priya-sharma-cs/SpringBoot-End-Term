package com.app.biketaxi_dispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "captain_id", nullable = false)
	private Captain captain;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ride_id", nullable = false, unique = true)
	private Ride ride;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected LedgerEntry() {
	}

	public LedgerEntry(Captain captain, Ride ride, BigDecimal amount) {
		this.captain = captain;
		this.ride = ride;
		this.amount = amount;
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); }

	public Long getId() { return id; }
	public Captain getCaptain() { return captain; }
	public Ride getRide() { return ride; }
	public BigDecimal getAmount() { return amount; }
	public Instant getCreatedAt() { return createdAt; }
}
