package lt.cartogether.service;

import lt.cartogether.model.GeoPoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DetourServiceTest {

    @Test
    void calculateDetourSuccess(){
        RouteService routeService = mock(RouteService.class);
        DetourService detourService = new DetourService(routeService);

        GeoPoint vilnius = new GeoPoint(54.6872, 25.2797);
        GeoPoint kaunas = new GeoPoint(54.8985, 23.9036);
        GeoPoint pickup = new GeoPoint(54.7000, 25.2000);
        GeoPoint dropoff = new GeoPoint(54.8500, 24.0000);

        when(routeService.calculateDuration(List.of(vilnius, kaunas))).thenReturn(65.0);

        when(routeService.calculateDuration(List.of(vilnius, pickup, dropoff, kaunas))).thenReturn(75.0);

        double detour = detourService.calculateDetour(vilnius, kaunas, pickup, dropoff);

        assertEquals(10.0, detour, 0.001);
    }
}
