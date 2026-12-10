package com.yallahnsafro.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * One trip being planned: where, from where, when, with how many travelers,
 * plus its preferences, its generated itinerary and its budget estimate.
 */
public class TripPlan {
    private String planId;
    private String destination;
    private String departureCity;
    private LocalDate startDate;
    private LocalDate endDate;
    private int numberOfTravelers;
    private TripStatus status = TripStatus.DRAFT;
    private LocalDateTime lastModifiedAt = LocalDateTime.now();
    private TravelPreferences preferences;
    private Itinerary itinerary;
    private BudgetEstimate budgetEstimate;

    public TripPlan(String planId, String destination, String departureCity, LocalDate startDate,
                    LocalDate endDate, int numberOfTravelers, TravelPreferences preferences) {
        if (planId == null || planId.isBlank()) throw new IllegalArgumentException("Plan id is required");
        this.planId = planId;
        this.preferences = preferences;
        updateTripDetails(destination, departureCity, startDate, endDate, numberOfTravelers);
    }

    /** Change the basic details. Any generated itinerary/budget no longer matches, so it is dropped. */
    public void updateTripDetails(String destination, String departureCity, LocalDate startDate,
                                  LocalDate endDate, int numberOfTravelers) {
        if (destination == null || destination.isBlank()) throw new IllegalArgumentException("Destination is required");
        if (endDate != null && startDate != null && endDate.isBefore(startDate))
            throw new IllegalArgumentException("End date is before start date");
        if (numberOfTravelers < 1) throw new IllegalArgumentException("At least one traveler is required");
        this.destination = destination;
        this.departureCity = departureCity;
        this.startDate = startDate;
        this.endDate = endDate;
        this.numberOfTravelers = numberOfTravelers;
        this.itinerary = null;
        this.budgetEstimate = null;
        touch();
    }

    public void editTravelPreferences(TravelPreferences preferences) {
        this.preferences = preferences;
        this.itinerary = null;
        this.budgetEstimate = null;
        touch();
    }

    /** Diagram API: the itinerary generated for this plan (null until generated). */
    public Itinerary requestItinerary() { return itinerary; }

    /** Diagram API: mark the plan as saved (updates lastModifiedAt). */
    public void save() { touch(); }

    public void touch() { lastModifiedAt = LocalDateTime.now(); }

    public int numberOfDays() {
        if (startDate == null || endDate == null) return 0;
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public int numberOfNights() {
        if (startDate == null || endDate == null) return 0;
        return (int) ChronoUnit.DAYS.between(startDate, endDate);
    }

    public String getPlanId() { return planId; }
    public String getDestination() { return destination; }
    public String getDepartureCity() { return departureCity; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getNumberOfTravelers() { return numberOfTravelers; }
    public TripStatus getStatus() { return status; }
    public void setStatus(TripStatus status) { this.status = status; touch(); }
    public LocalDateTime getLastModifiedAt() { return lastModifiedAt; }
    public TravelPreferences getPreferences() { return preferences; }
    public Itinerary getItinerary() { return itinerary; }
    public void setItinerary(Itinerary itinerary) { this.itinerary = itinerary; touch(); }
    public BudgetEstimate getBudgetEstimate() { return budgetEstimate; }
    public void setBudgetEstimate(BudgetEstimate budgetEstimate) { this.budgetEstimate = budgetEstimate; touch(); }
}
