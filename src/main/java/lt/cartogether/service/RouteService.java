package lt.cartogether.service;

import lt.cartogether.model.GeoPoint;

import java.util.List;

public interface RouteService {

    double calculateDuration(List<GeoPoint> points);
}
