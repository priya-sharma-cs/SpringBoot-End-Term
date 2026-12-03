package com.app.biketaxi_dispatch.dto;

import com.app.biketaxi_dispatch.model.AvailabilityStatus;
import com.app.biketaxi_dispatch.model.CaptainStatus;
import com.app.biketaxi_dispatch.model.OfferStatus;
import com.app.biketaxi_dispatch.model.RideStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public final class ApiDtos {
	private ApiDtos() {
	}

	public record RiderRequest(@NotBlank String name, @NotBlank @Email String email,
			@NotBlank String phone) {
	}

	public record CaptainRequest(@NotBlank String name, @NotBlank String phone,
			@NotBlank String vehicleNumber) {
	}

	public record ApprovalRequest(@NotNull Boolean approved) {
	}

	public record AvailabilityRequest(@NotNull AvailabilityStatus availability) {
	}

	public record LocationRequest(
			@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) {
	}

	public record FareRequest(@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double pickupLatitude,
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double pickupLongitude,
			@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double destinationLatitude,
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double destinationLongitude) {
	}

	public record FareEstimate(BigDecimal distanceKm, Integer durationMinutes, BigDecimal fare,
			String routeSource) {
	}

	public record RideRequest(@NotNull Long riderId, @NotBlank String pickup,
			@NotBlank String destination,
			@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double pickupLatitude,
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double pickupLongitude,
			@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double destinationLatitude,
			@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double destinationLongitude) {
	}

	public record CaptainAction(@NotNull Long captainId) {
	}

	public record StartRideRequest(@NotNull Long captainId, @NotBlank String otp) {
	}

	public record CancelRideRequest(@NotNull Long riderId) {
	}

	public record RiderView(Long id, String name, String email, String phone, Instant createdAt) {
	}

	public record CaptainView(Long id, String name, String phone, String vehicleNumber,
			CaptainStatus status, AvailabilityStatus availability, BigDecimal earnings,
			Double latitude, Double longitude, Instant createdAt) {
	}

	public record RideView(Long id, Long riderId, String riderName, Long captainId, String captainName,
			String pickup, String destination, double pickupLatitude, double pickupLongitude,
			double destinationLatitude, double destinationLongitude, BigDecimal distanceKm,
			BigDecimal fare, RideStatus status, String otp, Instant createdAt, Instant completedAt) {
	}

	public record OfferView(Long id, Long rideId, OfferStatus status, Instant expiresAt,
			String pickup, String destination, BigDecimal fare, BigDecimal distanceKm) {
	}

	public record EarningsView(Long captainId, String captainName, BigDecimal total,
			java.util.List<LedgerView> transactions) {
	}

	public record LedgerView(Long id, Long rideId, BigDecimal amount, Instant createdAt) {
	}

	public record AdminDashboard(long riders, long captains, long pendingCaptains,
			long activeRides, long completedRides, BigDecimal totalEarnings) {
	}
}
