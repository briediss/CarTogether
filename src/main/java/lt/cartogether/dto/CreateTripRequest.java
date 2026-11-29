package lt.cartogether.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CreateTripRequest {

    private String departureCity;
    private String arrivalCity;
    private LocalDateTime departureTime;
    private int totalSeats;
    private double distanceKm;
    private double fuelConsumption;
    private double fuelPrice;
}
