package com.yallahnsafro.service;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.Itinerary;
import com.yallahnsafro.model.ItineraryDay;
import com.yallahnsafro.model.ItineraryItem;
import com.yallahnsafro.model.RestaurantOption;
import com.yallahnsafro.model.TripPlan;
import com.yallahnsafro.provider.ExternalAIService;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Builds the day-by-day itinerary (FR3) with simple rules:
 *   Day 1: flight, hotel check-in, dinner.
 *   Middle days: activity, lunch, activity, dinner.
 *   Last day: activity, lunch, return flight.
 * Activities matching the traveler's interests come first.
 * If an external AI service is available it may propose the schedule instead;
 * in this build none is configured, so the rules always do the work (the
 * diagram's "rule-based fallback").
 */
@Service
public class ItineraryPlanner {
    private final ExternalAIService aiService;

    public ItineraryPlanner() { this.aiService = null; }
    public ItineraryPlanner(ExternalAIService aiService) { this.aiService = aiService; }

    /** True only when an AI service is wired AND available (diagram field: aiEnabled). */
    public boolean isAiEnabled() { return aiService != null && aiService.isAvailable(); }

    /** The options picked for a plan, before they are placed into days. */
    public static class Selection {
        public FlightOption flight;
        public HotelOption hotel;
        public List<ActivityOption> activities = new ArrayList<>();
        public List<RestaurantOption> restaurants = new ArrayList<>();
    }

    public Selection selectOptions(TripPlan plan, SearchResult options) {
        Selection s = new Selection();
        s.flight = options.getFlights().stream()
                .min(Comparator.comparing(f -> f.getPrice().getAmount())).orElse(null);
        s.hotel = plan.numberOfNights() == 0 ? null : options.getHotels().stream()
                .min(Comparator.comparing(h -> h.getPrice().getAmount())).orElse(null);

        List<String> interests = plan.getPreferences().getInterests();
        s.activities = new ArrayList<>(options.getActivities());
        // Interest-matching activities first, then cheapest first.
        s.activities.sort((a, b) -> {
            boolean am = interests.stream().anyMatch(a::matchesInterest);
            boolean bm = interests.stream().anyMatch(b::matchesInterest);
            if (am != bm) return am ? -1 : 1;
            return a.getPrice().getAmount().compareTo(b.getPrice().getAmount());
        });
        s.restaurants = new ArrayList<>(options.getRestaurants());
        s.restaurants.sort(Comparator.comparing(r -> r.getPrice().getAmount()));
        return s;
    }

    public Itinerary generateItinerary(TripPlan plan, SearchResult options) {
        if (isAiEnabled()) {
            Itinerary proposed = aiService.proposeSchedule(plan, options);
            if (proposed != null) return proposed;
        }
        return generateFallbackItinerary(plan, options);
    }

    /** The rule-based generation — also the fallback when the AI is unavailable. */
    public Itinerary generateFallbackItinerary(TripPlan plan, SearchResult options) {
        Selection s = selectOptions(plan, options);
        Itinerary itinerary = new Itinerary(UUID.randomUUID().toString());
        int dayCount = plan.numberOfDays();
        int activityIndex = 0;
        int restaurantIndex = 0;

        for (int i = 0; i < dayCount; i++) {
            ItineraryDay day = new ItineraryDay(i + 1, plan.getStartDate().plusDays(i));
            boolean first = i == 0;
            boolean last = i == dayCount - 1 && dayCount > 1;

            if (first && s.flight != null) {
                ItineraryItem flight = item("Flight with " + s.flight.getAirline(), s.flight);
                flight.setTimes(s.flight.getDepartureAt() == null ? LocalTime.of(9, 0) : s.flight.getDepartureAt().toLocalTime(),
                        s.flight.getArrivalAt() == null ? LocalTime.of(12, 0) : s.flight.getArrivalAt().toLocalTime());
                day.addItem(flight);
            }
            if (first && s.hotel != null) {
                ItineraryItem checkIn = item("Check-in at " + s.hotel.getName(), s.hotel);
                checkIn.setTimes(LocalTime.of(14, 0), LocalTime.of(15, 0));
                day.addItem(checkIn);
            }
            if (!s.activities.isEmpty() && (!first || dayCount == 1)) {
                ActivityOption a = s.activities.get(activityIndex++ % s.activities.size());
                ItineraryItem act = item(a.getName(), a);
                act.setTimes(LocalTime.of(10, 0), LocalTime.of(12, 0));
                day.addItem(act);
            }
            if (!s.restaurants.isEmpty()) {
                RestaurantOption r = s.restaurants.get(restaurantIndex++ % s.restaurants.size());
                ItineraryItem lunch = item("Lunch at " + r.getName(), r);
                lunch.setTimes(LocalTime.of(13, 0), LocalTime.of(14, 0));
                day.addItem(lunch);
            }
            if (!first && !s.activities.isEmpty()) {
                ActivityOption a = s.activities.get(activityIndex++ % s.activities.size());
                ItineraryItem act = item(a.getName(), a);
                act.setTimes(LocalTime.of(15, 30), LocalTime.of(17, 30));
                day.addItem(act);
            }
            if (!s.restaurants.isEmpty()) {
                RestaurantOption r = s.restaurants.get(restaurantIndex++ % s.restaurants.size());
                ItineraryItem dinner = item("Dinner at " + r.getName(), r);
                dinner.setTimes(LocalTime.of(20, 0), LocalTime.of(21, 30));
                day.addItem(dinner);
            }
            if (last) {
                ItineraryItem back = new ItineraryItem(newId(), "Return flight");
                back.setTimes(LocalTime.of(17, 0), LocalTime.of(20, 0));
                day.addItem(back);
            }
            itinerary.addDay(day);
        }
        plan.setItinerary(itinerary);
        return itinerary;
    }

    /** After the traveler edits his preferences, the itinerary is generated again. */
    public Itinerary regenerateAfterPreferencesEdit(TripPlan plan, SearchResult options) {
        return generateItinerary(plan, options);
    }

    private ItineraryItem item(String title, com.yallahnsafro.model.TravelOption option) {
        ItineraryItem item = new ItineraryItem(newId(), title);
        item.setOption(option);
        return item;
    }

    private String newId() { return UUID.randomUUID().toString(); }
}
