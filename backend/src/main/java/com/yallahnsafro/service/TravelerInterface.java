package com.yallahnsafro.service;

import com.yallahnsafro.model.Itinerary;
import com.yallahnsafro.model.TravelPreferences;
import com.yallahnsafro.model.Traveler;
import com.yallahnsafro.model.TripPlan;
import com.yallahnsafro.provider.SearchCriteria;
import com.yallahnsafro.repository.TripPlanRepository;
import java.time.LocalDate;

/**
 * The traveler-facing facade from the class diagram: the ONE entry point the UI
 * (here: the /api/plan endpoint of TravelController) talks to. Enter preferences,
 * get/view/edit the itinerary, save the plan, open a provider link — everything
 * is delegated to Traveler, SearchEngine, ItineraryPlanner and TripPlanRepository.
 */
public class TravelerInterface {
    private final Traveler traveler;
    private final TripPlanRepository repository;
    private final SearchEngine searchEngine;
    private final ItineraryPlanner planner;
    private String currentPlanId;

    public TravelerInterface(Traveler traveler, TripPlanRepository repository,
                             SearchEngine searchEngine, ItineraryPlanner planner) {
        this.traveler = traveler;
        this.repository = repository;
        this.searchEngine = searchEngine;
        this.planner = planner;
    }

    /** FR1/FR2: the traveler enters the trip details and preferences; a plan is created. */
    public TripPlan enterTravelPreferences(String destination, String departureCity, LocalDate startDate,
                                           LocalDate endDate, int travelers, TravelPreferences preferences) {
        TripPlan plan = traveler.createTripPlan(destination, departureCity, startDate, endDate, travelers, preferences);
        currentPlanId = plan.getPlanId();
        return plan;
    }

    /** Generate (or return) the itinerary of a plan. Airport codes are the demo defaults. */
    public Itinerary getItinerary(String planId) {
        return getItinerary(planId, "CMN", "CDG", "FR", "MA");
    }

    public Itinerary getItinerary(String planId, String originAirport, String destinationAirport,
                                  String countryCode, String nationality) {
        TripPlan plan = requirePlan(planId);
        if (plan.requestItinerary() == null) {
            SearchCriteria criteria = SearchCriteria.fromTrip(plan, originAirport, destinationAirport, countryCode, nationality);
            planner.generateItinerary(plan, searchEngine.search(criteria));
        }
        return plan.requestItinerary();
    }

    public Itinerary viewItinerary(String planId) { return getItinerary(planId); }
    public Itinerary editItinerary(String planId) { return getItinerary(planId); }
    public TripPlan editTripPlan(String planId) { return requirePlan(planId); }

    /** FR7: persist the plan in the repository. */
    public void saveTripPlan(String planId) {
        TripPlan plan = requirePlan(planId);
        plan.save();
        traveler.saveTripPlan(plan);
        repository.save(plan);
        currentPlanId = planId;
    }

    /** FR8: the outbound provider link of an option (the browser opens it). */
    public String openProviderLink(String url) {
        if (url == null || url.isBlank()) throw new IllegalArgumentException("Provider link is required");
        return url;
    }

    public String getCurrentPlanId() { return currentPlanId; }
    public Traveler getTraveler() { return traveler; }

    private TripPlan requirePlan(String planId) {
        return traveler.reopenTripPlan(planId)
                .or(() -> repository.load(planId))
                .orElseThrow(() -> new IllegalArgumentException("Unknown plan: " + planId));
    }
}
