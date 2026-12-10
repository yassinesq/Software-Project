package com.yallahnsafro.service;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.ItemCategory;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.RestaurantOption;
import com.yallahnsafro.model.TravelOption;
import com.yallahnsafro.model.TravelPreferences;
import com.yallahnsafro.model.TripPlan;
import com.yallahnsafro.provider.DuffelFlightProvider;
import com.yallahnsafro.provider.FlightProvider;
import com.yallahnsafro.provider.HotelProvider;
import com.yallahnsafro.provider.LiteApiHotelProvider;
import com.yallahnsafro.provider.PlacesProvider;
import com.yallahnsafro.provider.SampleDataProvider;
import com.yallahnsafro.provider.SearchCriteria;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * The search brain. For each category it first tries the LIVE provider
 * (Duffel for flights, LiteAPI for hotels); if that fails or finds nothing,
 * it uses the SAMPLE provider and writes a warning (FR10). Restaurants and
 * activities come from the sample provider until a places API is connected.
 */
@Service
public class SearchEngine {
    private final FlightProvider flights;     // can be null = no live flight provider
    private final HotelProvider hotels;       // can be null = no live hotel provider
    private final PlacesProvider places;      // the sample provider in this build
    private final SampleDataProvider fallback;

    /** Spring wiring: the real adapters of this app. */
    @org.springframework.beans.factory.annotation.Autowired
    public SearchEngine(DuffelFlightProvider flights, LiteApiHotelProvider hotels, SampleDataProvider fallback) {
        this((FlightProvider) flights, (HotelProvider) hotels, (PlacesProvider) fallback, fallback);
    }

    /** Manual wiring (tests, demos): any providers, nulls allowed. */
    public SearchEngine(FlightProvider flights, HotelProvider hotels, PlacesProvider places, SampleDataProvider fallback) {
        this.flights = flights;
        this.hotels = hotels;
        this.places = places;
        this.fallback = fallback;
    }

    public SearchResult search(SearchCriteria c) {
        Map<ItemCategory, String> sources = new EnumMap<>(ItemCategory.class);
        List<String> warnings = new ArrayList<>();

        List<FlightOption> flightList = new ArrayList<>();
        if (flights != null) {
            try { flightList = flights.searchFlights(c); } catch (Exception e) { warnings.add("Flights: " + e.getMessage() + " Sample data used."); }
        }
        if (flightList.isEmpty()) { flightList = fallback.searchFlights(c); sources.put(ItemCategory.FLIGHT, fallback.name()); }
        else sources.put(ItemCategory.FLIGHT, flights.name());

        List<HotelOption> hotelList = new ArrayList<>();
        if (hotels != null) {
            try { hotelList = hotels.searchHotels(c); } catch (Exception e) { warnings.add("Hotels: " + e.getMessage() + " Sample data used."); }
        }
        if (hotelList.isEmpty()) { hotelList = fallback.searchHotels(c); sources.put(ItemCategory.HOTEL, fallback.name()); }
        else sources.put(ItemCategory.HOTEL, hotels.name());

        List<RestaurantOption> restaurantList;
        List<ActivityOption> activityList;
        try {
            restaurantList = places.searchRestaurants(c);
            activityList = places.searchActivities(c);
        } catch (Exception e) {
            restaurantList = fallback.searchRestaurants(c);
            activityList = fallback.searchActivities(c);
            warnings.add("Places: " + e.getMessage() + " Sample data used.");
        }
        sources.put(ItemCategory.RESTAURANT, places.name());
        sources.put(ItemCategory.ACTIVITY, places.name());

        return new SearchResult(flightList, hotelList, restaurantList, activityList, sources, warnings);
    }

    // ----- Diagram API (class diagram, "SearchEngine" box) -----
    public boolean isFallbackEnabled() { return fallback != null; }
    public TravelPreferences getUserPreferences(TripPlan plan) { return plan.getPreferences(); }
    public List<FlightOption> retrieveFlights(SearchCriteria c) { return search(c).getFlights(); }
    public List<HotelOption> retrieveHotels(SearchCriteria c) { return search(c).getHotels(); }
    public List<RestaurantOption> retrieveRestaurants(SearchCriteria c) { return search(c).getRestaurants(); }
    public List<ActivityOption> retrieveActivities(SearchCriteria c) { return search(c).getActivities(); }
    public List<TravelOption> retrieveLocations(SearchCriteria c) { return retrieveInfo(c); }

    public List<TravelOption> retrieveInfo(SearchCriteria c) {
        SearchResult r = search(c);
        List<TravelOption> all = new ArrayList<>();
        all.addAll(r.getFlights());
        all.addAll(r.getHotels());
        all.addAll(r.getRestaurants());
        all.addAll(r.getActivities());
        return all;
    }

    public List<PriceInfo> retrievePrices(SearchCriteria c) {
        List<PriceInfo> prices = new ArrayList<>();
        for (TravelOption o : retrieveInfo(c)) if (o.getPrice() != null) prices.add(o.getPrice());
        return prices;
    }

    /** Search using ONLY the sample data, ignoring live providers. */
    public SearchResult useFallbackData(SearchCriteria c) {
        Map<ItemCategory, String> sources = new EnumMap<>(ItemCategory.class);
        sources.put(ItemCategory.FLIGHT, fallback.name());
        sources.put(ItemCategory.HOTEL, fallback.name());
        sources.put(ItemCategory.RESTAURANT, fallback.name());
        sources.put(ItemCategory.ACTIVITY, fallback.name());
        return new SearchResult(fallback.searchFlights(c), fallback.searchHotels(c),
                fallback.searchRestaurants(c), fallback.searchActivities(c), sources,
                List.of("Fallback sample data requested explicitly."));
    }
}
