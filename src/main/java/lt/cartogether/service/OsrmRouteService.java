package lt.cartogether.service;

import org.springframework.beans.factory.annotation.Value;
import lt.cartogether.model.GeoPoint;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Service
public class OsrmRouteService implements RouteService{

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String osrmUrl;

    public OsrmRouteService(ObjectMapper objectMapper, @Value("${osrm.url:https://router.project-osrm.org}") String osrmUrl){
        this.objectMapper = objectMapper;
        this.osrmUrl = osrmUrl;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Override
    public double calculateDuration(List<GeoPoint> points){

        if (points == null || points.size() < 2){
            throw new IllegalArgumentException("At least two points are required");
        }

        StringBuilder coordinates = new StringBuilder();

        for (GeoPoint point : points){
            if (point == null){
                throw new IllegalArgumentException("Invalid route point");
            }

            if (!coordinates.isEmpty()){
                coordinates.append(";");
            }

            coordinates.append(point.getLongitude()).append(",").append(point.getLatitude());
        }

        String url = osrmUrl + "/route/v1/driving/" + coordinates + "?overview=false";

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200){
                throw new IllegalStateException("Route service unavailable");
            }

            JsonNode json = objectMapper.readTree(response.body());

            if (!"Ok".equals(json.path("code").asText()) || !json.path("routes").isArray() || json.path("routes").isEmpty()){
                throw new IllegalStateException("Route not found");
            }

            double seconds = json.path("routes")
                    .get(0)
                    .path("duration")
                    .asDouble(-1);

            if (seconds < 0){
                throw new IllegalStateException("Invalid route duration");
            }

            return seconds / 60.0;

        } catch (InterruptedException e){
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Route request interrupted", e);

        } catch (java.io.IOException e){
            throw new IllegalStateException("Route service unavailable", e);
        }
    }
}
