package lt.cartogether.controller;

import lt.cartogether.service.GeoapifyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final GeoapifyService geoapifyService;

    public LocationController(GeoapifyService geoapifyService){
        this.geoapifyService = geoapifyService;
    }

    @GetMapping("/search")
    public List<GeoapifyService.AddressSuggestion> searchAddresses(
            @RequestParam String text,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Double cityLat,
            @RequestParam(required = false) Double cityLon) {

        return geoapifyService.searchAddresses(text, city, cityLat, cityLon);
    }

    @GetMapping("/cities")
    public List<GeoapifyService.CitySuggestion> searchCities(@RequestParam String text) {
        return geoapifyService.searchCities(text);
    }
}
