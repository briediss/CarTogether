package lt.cartogether.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Trip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long tenantId;
    private String driverName;
    @ManyToOne
    @JoinColumn(name = "driver_id")
    private User driver;

    private String departureCity;
    private String arrivalCity;

    private Double departureLatitude;
    private Double departureLongitude;

    private Double arrivalLatitude;
    private Double arrivalLongitude;

    private LocalDateTime departureTime;
    private int availableSeats;
    private int totalSeats;
    private double distanceKm;
    private double fuelConsumption;
    private double fuelPrice;
    private double driverRating;
    private Integer detourMinutes;

    private Boolean cancelled = false;

    public Trip() {
    }
}
