package lt.cartogether.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GeoPoint {

    private double latitude;
    private double longitude;

    public GeoPoint(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
