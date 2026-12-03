package com.app.biketaxi_dispatch.service;

import com.app.biketaxi_dispatch.dto.ApiDtos.FareEstimate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FareService {
	private static final Logger logger = LoggerFactory.getLogger(FareService.class);
	private static final BigDecimal BASE_FARE = new BigDecimal("30.00");
	private static final BigDecimal PRICE_PER_KM = new BigDecimal("12.00");
	private static final BigDecimal SURGE_MULTIPLIER = BigDecimal.ONE;
	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(2)).build();
	private final ObjectMapper objectMapper;
	private final boolean osrmEnabled;

	public FareService(ObjectMapper objectMapper, @Value("${app.fare.osrm-enabled:true}") boolean osrmEnabled) {
		this.objectMapper = objectMapper;
		this.osrmEnabled = osrmEnabled;
	}

	public FareEstimate estimate(double pickupLatitude, double pickupLongitude,
			double destinationLatitude, double destinationLongitude) {
		Route route = getRoute(pickupLatitude, pickupLongitude, destinationLatitude, destinationLongitude);
		BigDecimal distance = BigDecimal.valueOf(route.distanceKm()).setScale(2, RoundingMode.HALF_UP);
		BigDecimal fare = BASE_FARE.add(distance.multiply(PRICE_PER_KM))
				.multiply(SURGE_MULTIPLIER).setScale(2, RoundingMode.HALF_UP);
		return new FareEstimate(distance, route.durationMinutes(), fare, route.source());
	}

	private Route getRoute(double pickupLatitude, double pickupLongitude,
			double destinationLatitude, double destinationLongitude) {
		if (!osrmEnabled) {
			return fallbackRoute(pickupLatitude, pickupLongitude, destinationLatitude, destinationLongitude);
		}
		String url = "https://router.project-osrm.org/route/v1/driving/"
				+ pickupLongitude + "," + pickupLatitude + ";"
				+ destinationLongitude + "," + destinationLatitude + "?overview=false";
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(url))
					.timeout(Duration.ofSeconds(3))
					.header("User-Agent", "BikeTaxiDispatchDemo/1.0")
					.GET().build();
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() == 200) {
				JsonNode route = objectMapper.readTree(response.body()).path("routes").path(0);
				if (route.hasNonNull("distance") && route.hasNonNull("duration")) {
					return new Route(route.path("distance").asDouble() / 1000.0,
							Math.max(1, (int) Math.ceil(route.path("duration").asDouble() / 60.0)), "OSRM");
				}
			}
			logger.warn("OSRM returned HTTP {}; using straight-line fare estimate", response.statusCode());
		} catch (IOException exception) {
			logger.warn("OSRM route lookup failed; using straight-line fare estimate: {}", exception.getMessage());
		} catch (JacksonException exception) {
			logger.warn("OSRM response could not be parsed; using straight-line fare estimate: {}", exception.getMessage());
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			logger.warn("OSRM route lookup interrupted; using straight-line fare estimate");
		} catch (IllegalArgumentException exception) {
			logger.warn("OSRM response could not be used; using straight-line fare estimate: {}", exception.getMessage());
		}
		return fallbackRoute(pickupLatitude, pickupLongitude, destinationLatitude, destinationLongitude);
	}

	private Route fallbackRoute(double pickupLatitude, double pickupLongitude,
			double destinationLatitude, double destinationLongitude) {
		double distanceKm = GeoUtils.distanceKm(pickupLatitude, pickupLongitude,
				destinationLatitude, destinationLongitude);
		return new Route(distanceKm, Math.max(1, (int) Math.ceil(distanceKm / 25 * 60)), "STRAIGHT_LINE");
	}

	private record Route(double distanceKm, int durationMinutes, String source) {
	}
}
