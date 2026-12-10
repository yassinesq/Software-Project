package com.yallahnsafro.model;

import java.time.Duration;
import java.time.LocalDateTime;

/** A flight suggestion: one airline offer between two airports. */
public class FlightOption extends TravelOption {
    private String airline;
    private String flightNumber;
    private String origin;        // airport code, for example "CMN"
    private String destination;   // airport code, for example "CDG"
    private LocalDateTime departureAt;
    private LocalDateTime arrivalAt;
    private int stops;

    public FlightOption(String id, String name, String location, PriceInfo price,
                        String airline, String flightNumber, String origin, String destination,
                        LocalDateTime departureAt, LocalDateTime arrivalAt, int stops) {
        super(id, name, location, price);
        this.airline = airline;
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departureAt = departureAt;
        this.arrivalAt = arrivalAt;
        this.stops = stops;
    }

    @Override public ItemCategory getCategory() { return ItemCategory.FLIGHT; }

    /** Flight time in minutes, from the departure and arrival times. */
    public int durationMinutes() {
        if (departureAt == null || arrivalAt == null) return 0;
        return (int) Duration.between(departureAt, arrivalAt).toMinutes();
    }

    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }
    public String getFlightNumber() { return flightNumber; }
    public void setFlightNumber(String flightNumber) { this.flightNumber = flightNumber; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public LocalDateTime getDepartureAt() { return departureAt; }
    public void setDepartureAt(LocalDateTime departureAt) { this.departureAt = departureAt; }
    public LocalDateTime getArrivalAt() { return arrivalAt; }
    public void setArrivalAt(LocalDateTime arrivalAt) { this.arrivalAt = arrivalAt; }
    public int getStops() { return stops; }
    public void setStops(int stops) { this.stops = stops; }
}
