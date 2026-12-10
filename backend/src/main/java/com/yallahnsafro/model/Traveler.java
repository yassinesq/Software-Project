package com.yallahnsafro.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The person planning trips. A traveler owns a list of trip plans. */
public class Traveler {
    private String travelerId;
    private String displayName;
    private final List<TripPlan> tripPlans = new ArrayList<>();

    public Traveler(String travelerId, String displayName) {
        if (travelerId == null || travelerId.isBlank()) throw new IllegalArgumentException("Traveler id is required");
        this.travelerId = travelerId;
        this.displayName = displayName;
    }

    /** Diagram API: create a new plan for this traveler and keep it in his list. */
    public TripPlan createTripPlan(String destination, String departureCity, LocalDate startDate,
                                   LocalDate endDate, int numberOfTravelers, TravelPreferences preferences) {
        TripPlan plan = new TripPlan(travelerId + "-plan-" + (tripPlans.size() + 1),
                destination, departureCity, startDate, endDate, numberOfTravelers, preferences);
        tripPlans.add(plan);
        return plan;
    }

    /** Diagram API: store a plan in this traveler's list (once). */
    public void saveTripPlan(TripPlan plan) { if (findTripPlan(plan.getPlanId()).isEmpty()) tripPlans.add(plan); }

    /** Diagram API: reopen one of this traveler's plans by id. */
    public Optional<TripPlan> reopenTripPlan(String planId) { return findTripPlan(planId); }

    /** Diagram API: delete one of this traveler's plans by id. */
    public void deleteTripPlan(String planId) { removeTripPlan(planId); }

    public void addTripPlan(TripPlan plan) {
        if (findTripPlan(plan.getPlanId()).isPresent())
            throw new IllegalArgumentException("Plan already added: " + plan.getPlanId());
        tripPlans.add(plan);
    }

    public boolean removeTripPlan(String planId) { return tripPlans.removeIf(p -> p.getPlanId().equals(planId)); }

    public Optional<TripPlan> findTripPlan(String planId) {
        return tripPlans.stream().filter(p -> p.getPlanId().equals(planId)).findFirst();
    }

    public String getTravelerId() { return travelerId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public List<TripPlan> getTripPlans() { return tripPlans; }
}
