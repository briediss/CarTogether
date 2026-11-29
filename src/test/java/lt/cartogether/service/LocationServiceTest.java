package lt.cartogether.service;

import lt.cartogether.model.GeoPoint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class LocationServiceTest {

    @Test
    void getLocationSuccess(){

        LocationService service = new LocationService();

        GeoPoint point = service.getLocation("grigiskes");

        assertEquals(54.68333, point.getLatitude(), 0.00001);
        assertEquals(25.08333, point.getLongitude(), 0.00001);
    }

    @Test
    void unknownLocation(){

        LocationService service = new LocationService();
        assertThrows(IllegalArgumentException.class, () -> service.getLocation("unknown"));
    }
}
