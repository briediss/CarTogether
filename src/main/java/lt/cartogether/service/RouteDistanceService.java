package lt.cartogether.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.URI;

@Service
public class RouteDistanceService {

    private final RestClient restClient = RestClient.builder()
            .defaultHeader("Accept-Encoding", "identity")
            .build();

    @Value("${osrm.url:https://router.project-osrm.org}")
    private String osrmUrl;

    public double calculateDistance(double departureLat, double departureLon, double arrivalLat, double arrivalLon) {

        if (!valid(departureLat, departureLon) || !valid(arrivalLat, arrivalLon)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid coordinates");
        }

        String url = osrmUrl.replaceAll("/route/v1/driving/?$", "")
                + "/route/v1/driving/"
                + departureLon + "," + departureLat + ";"
                + arrivalLon + "," + arrivalLat
                + "?overview=false";

        try {
            JsonNode response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null
                    || !"Ok".equals(response.path("code").asText())
                    || !response.path("routes").isArray()
                    || response.path("routes").isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Route not found");
            }

            double meters = response.path("routes").get(0).path("distance").asDouble();

            if (!Double.isFinite(meters) || meters <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid route distance");
            }

            return Math.round(meters / 100.0) / 10.0;

        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OSRM unavailable");
        }
    }

    private boolean valid(double lat, double lon) {
        return Double.isFinite(lat) && Double.isFinite(lon)
                && lat >= 53.8 && lat <= 56.5
                && lon >= 20.8 && lon <= 26.9;
    }
}