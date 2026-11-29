package lt.cartogether.service;

import lt.cartogether.model.GeoPoint;
import org.springframework.stereotype.Service;

@Service
public class LocationService {

    public GeoPoint getLocation(String location){
        if (location == null || location.isBlank()){
            throw new IllegalArgumentException("Location is required");
        }

        switch (location.toLowerCase()){

            case "grigiskes":
                return new GeoPoint(54.68333, 25.08333);

            case "vievis":
                return new GeoPoint(54.77259, 24.81129);

            case "elektrenai":
                return new GeoPoint(54.785, 24.661);

            case "zizmariai":
                return new GeoPoint(54.80725, 24.44073);

            default:
                throw new IllegalArgumentException("Unknown location");
        }
    }
}
