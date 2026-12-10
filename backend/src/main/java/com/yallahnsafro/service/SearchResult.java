package com.yallahnsafro.service;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.ItemCategory;
import com.yallahnsafro.model.RestaurantOption;
import java.util.List;
import java.util.Map;

/**
 * Everything one search found: flights, hotels, restaurants, activities,
 * plus, for each category, WHERE the data came from (sources) and any
 * warnings (for example "Duffel failed, sample data used").
 */
public class SearchResult {
    private final List<FlightOption> flights;
    private final List<HotelOption> hotels;
    private final List<RestaurantOption> restaurants;
    private final List<ActivityOption> activities;
    private final Map<ItemCategory, String> sources;
    private final List<String> warnings;

    public SearchResult(List<FlightOption> flights, List<HotelOption> hotels,
                        List<RestaurantOption> restaurants, List<ActivityOption> activities,
                        Map<ItemCategory, String> sources, List<String> warnings) {
        this.flights = flights;
        this.hotels = hotels;
        this.restaurants = restaurants;
        this.activities = activities;
        this.sources = sources;
        this.warnings = warnings;
    }

    /** True if at least one category had to use the fallback (sample) data. */
    public boolean usedFallback() { return !warnings.isEmpty(); }

    public List<FlightOption> getFlights() { return flights; }
    public List<HotelOption> getHotels() { return hotels; }
    public List<RestaurantOption> getRestaurants() { return restaurants; }
    public List<ActivityOption> getActivities() { return activities; }
    public Map<ItemCategory, String> getSources() { return sources; }
    public List<String> getWarnings() { return warnings; }
}
