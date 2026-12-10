package com.yallahnsafro.controller;

import com.yallahnsafro.model.BudgetEstimate;
import com.yallahnsafro.model.Itinerary;
import com.yallahnsafro.model.ItineraryDay;
import com.yallahnsafro.model.ItineraryItem;
import com.yallahnsafro.model.LiveFlight;
import com.yallahnsafro.model.LiveHotel;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.TravelPreferences;
import com.yallahnsafro.model.Traveler;
import com.yallahnsafro.model.TripPlan;
import com.yallahnsafro.repository.TripPlanRepository;
import com.yallahnsafro.service.BudgetCalculator;
import com.yallahnsafro.service.DuffelService;
import com.yallahnsafro.service.ItineraryPlanner;
import com.yallahnsafro.service.JsonDatabase;
import com.yallahnsafro.service.LiteApiService;
import com.yallahnsafro.service.SearchEngine;
import com.yallahnsafro.service.TravelerInterface;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The travel URLs used by the website:
 *
 *   GET /api/fares    → all flight routes and fares from data/db.json (js/engine.js)
 *   GET /api/health   → are live flights / hotels switched on?        (js/api.js)
 *   GET /api/flights  → real flight offers from Duffel                 (js/api.js)
 *   GET /api/hotels   → real hotel prices from LiteAPI                 (js/api.js)
 *
 * If live data is not available (no key, error, nothing found), /api/flights and /api/hotels answer
 *   { "live": false, "error": "why" }
 * and the website simply keeps using its own prices.
 */
@RestController
@RequestMapping("/api")
public class TravelController {

    private final JsonDatabase database;
    private final DuffelService duffel;
    private final LiteApiService liteApi;
    private final SearchEngine searchEngine;
    private final ItineraryPlanner planner;
    private final BudgetCalculator budgetCalculator;
    private final TripPlanRepository repository;

    public TravelController(JsonDatabase database, DuffelService duffel, LiteApiService liteApi,
                            SearchEngine searchEngine, ItineraryPlanner planner,
                            BudgetCalculator budgetCalculator, TripPlanRepository repository) {
        this.database = database;
        this.duffel = duffel;
        this.liteApi = liteApi;
        this.searchEngine = searchEngine;
        this.planner = planner;
        this.budgetCalculator = budgetCalculator;
        this.repository = repository;
    }

    @GetMapping("/fares")
    public Map<String, Object> fares() {
        Map<String, Object> answer = new HashMap<>();
        answer.put("note", database.getNote());
        answer.put("flights", database.getFlights());
        return answer;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, String> providers = new HashMap<>();
        providers.put("flights", "Duffel");
        providers.put("hotels", "LiteAPI");

        Map<String, Object> answer = new HashMap<>();
        answer.put("live", duffel.isConfigured() || liteApi.isConfigured());
        answer.put("flightsLive", duffel.isConfigured());
        answer.put("hotelsLive", liteApi.isConfigured());
        answer.put("backend", "java");
        answer.put("providers", providers);
        return answer;
    }

    // Example: /api/flights?origin=CMN&destination=CDG&departureDate=2027-01-20&returnDate=2027-01-27&adults=2
    @GetMapping("/flights")
    public Map<String, Object> flights(@RequestParam(defaultValue = "") String origin,
                                       @RequestParam(defaultValue = "") String destination,
                                       @RequestParam(defaultValue = "") String departureDate,
                                       @RequestParam(defaultValue = "") String returnDate,
                                       @RequestParam(defaultValue = "1") int adults) {
        if (!duffel.isConfigured()) {
            return notLive("Duffel not configured — add DUFFEL_ACCESS_TOKEN to the .env file.");
        }
        if (origin.isEmpty() || destination.isEmpty() || departureDate.isEmpty()) {
            return notLive("origin, destination and departureDate are required.");
        }
        if (returnDate.isEmpty()) {
            returnDate = departureDate;
        }

        try {
            List<LiveFlight> flights = duffel.searchFlights(origin, destination, departureDate, returnDate, Math.max(1, adults));
            Map<String, Object> answer = new HashMap<>();
            answer.put("live", true);
            answer.put("source", "duffel");
            answer.put("flights", flights);
            return answer;
        } catch (Exception e) {
            return notLive(e.getMessage());
        }
    }

    // Example: /api/hotels?city=Paris&countryCode=FR&checkIn=2027-01-20&checkOut=2027-01-27&adults=2&rooms=1&currency=USD
    // The prices in the answer are for all the rooms together.
    @GetMapping("/hotels")
    public Map<String, Object> hotels(@RequestParam(defaultValue = "") String city,
                                      @RequestParam(defaultValue = "") String countryCode,
                                      @RequestParam(defaultValue = "") String checkIn,
                                      @RequestParam(defaultValue = "") String checkOut,
                                      @RequestParam(defaultValue = "1") int adults,
                                      @RequestParam(defaultValue = "1") int rooms,
                                      @RequestParam(defaultValue = "USD") String currency) {
        if (!liteApi.isConfigured()) {
            return notLive("LiteAPI not configured — add LITEAPI_API_KEY to the .env file.");
        }
        if (city.isEmpty() || countryCode.isEmpty() || checkIn.isEmpty()) {
            return notLive("city, countryCode and checkIn are required.");
        }
        if (checkOut.isEmpty()) {
            checkOut = checkIn;
        }

        try {
            List<LiveHotel> hotels = liteApi.searchHotels(city, countryCode, checkIn, checkOut,
                    Math.max(1, adults), Math.max(1, rooms), currency);
            Map<String, Object> answer = new HashMap<>();
            answer.put("live", true);
            answer.put("source", "liteapi");
            answer.put("hotels", hotels);
            return answer;
        } catch (Exception e) {
            return notLive(e.getMessage());
        }
    }

    /**
     * POST /api/plan — the full Java planning flow of the class diagram:
     * TravelerInterface creates the plan, SearchEngine finds the options,
     * ItineraryPlanner builds the days, BudgetCalculator totals the budget.
     * Body (JSON): destination, departureCity, originAirport, destinationAirport,
     * countryCode, nationality, startDate, endDate, travelers, budget, currency, interests.
     */
    @PostMapping("/plan")
    public Map<String, Object> plan(@RequestBody Map<String, Object> body) {
        try {
            TravelPreferences prefs = new TravelPreferences(
                    new BigDecimal(text(body, "budget", "1500")), text(body, "currency", "USD"));
            Object interests = body.get("interests");
            if (interests instanceof List<?> list) for (Object i : list) prefs.addInterest(String.valueOf(i));

            TravelerInterface ui = new TravelerInterface(
                    new Traveler("web-traveler", "Web traveler"), repository, searchEngine, planner);
            TripPlan plan = ui.enterTravelPreferences(
                    text(body, "destination", "Paris"), text(body, "departureCity", "Casablanca"),
                    LocalDate.parse(text(body, "startDate", "2027-03-01")),
                    LocalDate.parse(text(body, "endDate", "2027-03-04")),
                    number(body, "travelers", 1), prefs);
            Itinerary itinerary = ui.getItinerary(plan.getPlanId(),
                    text(body, "originAirport", "CMN"), text(body, "destinationAirport", "CDG"),
                    text(body, "countryCode", "FR"), text(body, "nationality", "MA"));
            ui.saveTripPlan(plan.getPlanId());
            BudgetEstimate budget = budgetCalculator.calculateBudget(plan);

            Map<String, Object> answer = new HashMap<>();
            answer.put("planId", plan.getPlanId());
            answer.put("destination", plan.getDestination());
            List<Object> days = new ArrayList<>();
            for (ItineraryDay day : itinerary.getDays()) {
                Map<String, Object> d = new HashMap<>();
                d.put("dayNumber", day.getDayNumber());
                d.put("date", String.valueOf(day.getDate()));
                List<Object> items = new ArrayList<>();
                for (ItineraryItem item : day.getItems()) {
                    Map<String, Object> it = new HashMap<>();
                    it.put("title", item.getTitle());
                    it.put("time", item.getStartTime() == null ? "" : String.valueOf(item.getStartTime()));
                    it.put("category", item.category().name());
                    PriceInfo price = item.effectivePrice();
                    it.put("price", price == null ? null : price.getAmount());
                    it.put("currency", price == null ? null : price.getCurrency());
                    it.put("label", price == null ? null : price.displayLabel());
                    items.add(it);
                }
                d.put("items", items);
                days.add(d);
            }
            answer.put("days", days);
            Map<String, Object> b = new HashMap<>();
            b.put("total", budget.getTotalAmount());
            b.put("currency", budget.getCurrency());
            b.put("withinBudget", budget.isWithinBudget(prefs.getMaximumBudget()));
            Map<String, Object> cats = new HashMap<>();
            budget.getCategoryTotals().forEach((k, v) -> cats.put(k.name(), v));
            b.put("categories", cats);
            answer.put("budget", b);
            return answer;
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

    private String text(Map<String, Object> body, String key, String fallback) {
        Object v = body.get(key);
        return v == null || String.valueOf(v).isBlank() ? fallback : String.valueOf(v);
    }

    private int number(Map<String, Object> body, String key, int fallback) {
        Object v = body.get(key);
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v)); } catch (Exception e) { return fallback; }
    }

    private Map<String, Object> notLive(String error) {
        Map<String, Object> answer = new HashMap<>();
        answer.put("live", false);
        answer.put("error", error);
        return answer;
    }
}
