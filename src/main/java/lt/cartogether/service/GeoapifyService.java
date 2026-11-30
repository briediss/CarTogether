package lt.cartogether.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.URLEncoder;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeoapifyService {

    private final String apiKey;
    private final RestClient restClient = RestClient.create();

    public GeoapifyService(@Value("${geoapify.api-key:}") String apiKey){
        this.apiKey = apiKey;
    }

    public List<AddressSuggestion> searchAddresses(String text, String city, Double cityLat, Double cityLon){

        if (text == null || text.trim().length() < 3 || text.length() > 100){
            return List.of();
        }

        if (apiKey.isBlank()){
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Geoapify API key is missing");
        }

        String searchText = text.trim();

        String bias = "";

        if (cityLat != null && cityLon != null
                && Double.isFinite(cityLat) && Double.isFinite(cityLon)
                && cityLat >= 53.8 && cityLat <= 56.5
                && cityLon >= 20.8 && cityLon <= 26.9) {
            bias = "&bias=proximity:" + cityLon + "," + cityLat;
        }

        String encodedText = URLEncoder.encode(searchText, StandardCharsets.UTF_8);

        String url = "https://api.geoapify.com/v1/geocode/autocomplete"
                + "?text=" + encodedText
                + "&filter=countrycode:lt"
                + bias
                + "&format=json"
                + "&limit=10"
                + "&lang=lt"
                + "&apiKey=" + apiKey;

        try {
            JsonNode response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(JsonNode.class);

            List<AddressSuggestion> addresses = new ArrayList<>();

            if (response != null && response.path("results").isArray()) {
                for (JsonNode result : response.path("results")) {

                    if (city != null && !city.isBlank()
                            && !result.path("city").asText().equalsIgnoreCase(city.trim())) {
                        continue;
                    }

                    if (!result.path("lat").isNumber() || !result.path("lon").isNumber()) {
                        continue;
                    }

                    addresses.add(new AddressSuggestion(
                            result.path("formatted").asText(),
                            result.path("lat").asDouble(),
                            result.path("lon").asDouble()
                    ));
                }
            }

            if (addresses.isEmpty() || text.matches(".*\\d.*")) {
                String street = text.trim()
                        .replaceAll("(?i)\\s+g\\.?$", " gatvė")
                        .replaceAll("(?i)\\s+pr\\.?$", " prospektas")
                        .replaceAll("(?i)\\s+al\\.?$", " alėja");
                street = street.replaceAll("(?i)\\s+g\\.?$", "").trim();

                String houseNumber = "";
                java.util.regex.Matcher matcher = java.util.regex.Pattern
                        .compile("(\\d+[a-zA-Z]?)$")
                        .matcher(text.trim());

                if (matcher.find()) {
                    houseNumber = matcher.group(1);
                }

                String fallbackUrl = "https://api.geoapify.com/v1/geocode/search"
                        + "?street=" + URLEncoder.encode(street, StandardCharsets.UTF_8)
                        + "&city=" + URLEncoder.encode(city == null ? "" : city.trim(), StandardCharsets.UTF_8)
                        + (houseNumber.isEmpty() ? "" : "&housenumber=" + houseNumber)
                        + "&filter=countrycode:lt"
                        + "&format=json"
                        + "&limit=10"
                        + "&lang=lt"
                        + "&apiKey=" + apiKey;

                JsonNode fallbackResponse = restClient.get()
                        .uri(URI.create(fallbackUrl))
                        .retrieve()
                        .body(JsonNode.class);

                if (fallbackResponse != null) {
                    for (JsonNode result : fallbackResponse.path("results")) {

                        if (city != null && !city.isBlank()
                                && !result.path("city").asText().equalsIgnoreCase(city.trim())) {
                            continue;
                        }

                        if (!houseNumber.isEmpty()
                                && !houseNumber.equalsIgnoreCase(result.path("housenumber").asText())) {
                            continue;
                        }
                        if (!result.path("lat").isNumber() || !result.path("lon").isNumber()) {
                            continue;
                        }

                        addresses.add(new AddressSuggestion(
                                result.path("formatted").asText(),
                                result.path("lat").asDouble(),
                                result.path("lon").asDouble()
                        ));
                    }
                }

                if (houseNumber.isEmpty() && !addresses.isEmpty()) {
                    AddressSuggestion first = addresses.get(0);

                    return List.of(new AddressSuggestion(
                            text.trim() + ", " + city,
                            first.lat(),
                            first.lon()
                    ));
                }

                if (!houseNumber.isEmpty()) {
                    final String number = houseNumber;

                    return addresses.stream()
                            .filter(address -> address.formatted().matches(
                                    "(?i).*\\b" + java.util.regex.Pattern.quote(number) + "\\b.*"))
                            .toList();
                }
            }

            return addresses;

        } catch (RestClientException e){
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Address search unavailable");
        }
    }

    public List<CitySuggestion> searchCities(String text) {
        if (text == null || text.trim().length() < 2 || text.length() > 100) {
            return List.of();
        }

        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Geoapify API key is missing");
        }

        String url = "https://api.geoapify.com/v1/geocode/autocomplete"
                + "?text=" + URLEncoder.encode(text.trim(), StandardCharsets.UTF_8)
                + "&type=city"
                + "&filter=countrycode:lt"
                + "&format=json"
                + "&limit=10"
                + "&lang=lt"
                + "&apiKey=" + apiKey;

        try {
            JsonNode response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(JsonNode.class);

            List<CitySuggestion> cities = new ArrayList<>();

            if (response == null) {
                return cities;
            }

            for (JsonNode result : response.path("results")) {
                String city = result.path("city").asText();

                if (city.isBlank()) {
                    continue;
                }

                boolean exists = cities.stream()
                        .anyMatch(item -> item.name().equalsIgnoreCase(city));

                if (!exists) {
                    cities.add(new CitySuggestion(
                            city,
                            result.path("lat").asDouble(),
                            result.path("lon").asDouble()
                    ));
                }
            }

            return cities;

        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "City search unavailable");
        }
    }

    public record CitySuggestion(String name, double lat, double lon) {
    }

    public record AddressSuggestion(String formatted, double lat, double lon){
    }
}
