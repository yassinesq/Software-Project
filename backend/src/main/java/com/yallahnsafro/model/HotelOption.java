package com.yallahnsafro.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A hotel suggestion for the trip dates. Its price is per night. */
public class HotelOption extends TravelOption {
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Float starRating;   // can be empty (null) if the provider does not give it

    public HotelOption(String id, String name, String location, PriceInfo price,
                       LocalDate checkIn, LocalDate checkOut, Float starRating) {
        super(id, name, location, price);
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.starRating = starRating;
    }

    @Override public ItemCategory getCategory() { return ItemCategory.HOTEL; }

    public int numberOfNights() {
        if (checkIn == null || checkOut == null) return 0;
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public String getAddress() { return getLocation(); }
    public LocalDate getCheckIn() { return checkIn; }
    public void setCheckIn(LocalDate checkIn) { this.checkIn = checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public void setCheckOut(LocalDate checkOut) { this.checkOut = checkOut; }
    public Float getStarRating() { return starRating; }
    public void setStarRating(Float starRating) { this.starRating = starRating; }
}
