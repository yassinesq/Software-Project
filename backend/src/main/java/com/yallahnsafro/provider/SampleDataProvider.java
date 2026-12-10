package com.yallahnsafro.provider;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.FareOption;
import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.FlightRoute;
import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.PricingUnit;
import com.yallahnsafro.model.RestaurantOption;
import com.yallahnsafro.service.JsonDatabase;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The demo provider: always works, even with no API keys (FR10).
 * Flights come from the fare table in data/db.json; hotels, restaurants and
 * activities are generated for the destination city. EVERY price is labeled
 * SAMPLE, so the user always knows this is demonstration data, never real prices.
 */
@Component
public class SampleDataProvider implements FlightProvider, HotelProvider, PlacesProvider {
    private final JsonDatabase database;

    public SampleDataProvider(JsonDatabase database) { this.database = database; }

    @Override public String name() { return "Sample data"; }

    @Override
    public List<FlightOption> searchFlights(SearchCriteria c) {
        List<FlightOption> result = new ArrayList<>();
        String city = c.getDestinationCity() == null ? "" : c.getDestinationCity();
        int n = 1;
        for (FlightRoute route : database.getFlights()) {
            if (!route.getToCity().equalsIgnoreCase(city)) continue;
            for (FareOption fare : route.getOptions()) {
                LocalDateTime dep = LocalDateTime.of(c.getStartDate(), parseTime(fare.getDeparture()));
                LocalDateTime arr = dep.plusMinutes((long) (fare.getDurationHrs() * 60));
                PriceInfo price = PriceInfo.sample(fare.getPriceUSD(), "USD", PricingUnit.PER_PERSON);
                result.add(new FlightOption("sample-flight-" + (n++),
                        fare.getAirline() + " " + route.getFromCode() + " → " + route.getToCode(),
                        route.getToCity(), price, fare.getAirline(), "", route.getFromCode(), route.getToCode(),
                        dep, arr, fare.getStops()));
                if (result.size() >= 4) return result;
            }
        }
        if (result.isEmpty()) { // no fare table entry for this city: two generic sample flights
            LocalDateTime dep = LocalDateTime.of(c.getStartDate(), LocalTime.of(9, 0));
            result.add(new FlightOption("sample-flight-1", "Sample Air " + c.getOriginAirport() + " → " + c.getDestinationAirport(),
                    city, PriceInfo.sample(280, "USD", PricingUnit.PER_PERSON), "Sample Air", "",
                    c.getOriginAirport(), c.getDestinationAirport(), dep, dep.plusHours(3), 0));
            result.add(new FlightOption("sample-flight-2", "Demo Wings " + c.getOriginAirport() + " → " + c.getDestinationAirport(),
                    city, PriceInfo.sample(340, "USD", PricingUnit.PER_PERSON), "Demo Wings", "",
                    c.getOriginAirport(), c.getDestinationAirport(), dep.plusHours(4), dep.plusHours(8), 1));
        }
        return result;
    }

    @Override
    public List<HotelOption> searchHotels(SearchCriteria c) {
        String city = c.getDestinationCity();
        List<HotelOption> result = new ArrayList<>();
        result.add(new HotelOption("sample-hotel-1", "Hotel " + city + " Center", city,
                PriceInfo.sample(60, "USD", PricingUnit.PER_NIGHT), c.getStartDate(), c.getEndDate(), 3f));
        result.add(new HotelOption("sample-hotel-2", "Hotel " + city + " Medina", city,
                PriceInfo.sample(95, "USD", PricingUnit.PER_NIGHT), c.getStartDate(), c.getEndDate(), 4f));
        result.add(new HotelOption("sample-hotel-3", "Grand " + city + " Palace", city,
                PriceInfo.sample(150, "USD", PricingUnit.PER_NIGHT), c.getStartDate(), c.getEndDate(), 5f));
        return result;
    }

    @Override
    public List<RestaurantOption> searchRestaurants(SearchCriteria c) {
        String city = c.getDestinationCity();
        List<RestaurantOption> result = new ArrayList<>();
        result.add(restaurant("sample-restaurant-1", "Chez " + city, city, "Local", 18, "11:00-23:00"));
        result.add(restaurant("sample-restaurant-2", "La Table du Voyageur", city, "International", 28, "12:00-23:30"));
        result.add(restaurant("sample-restaurant-3", "Café de la Gare", city, "Café", 12, "07:00-22:00"));
        return result;
    }

    @Override
    public List<ActivityOption> searchActivities(SearchCriteria c) {
        String city = c.getDestinationCity();
        List<ActivityOption> result = new ArrayList<>();
        result.add(activity("sample-activity-1", city + " old town walking tour", city, "Walking Tour", 25, 120, "09:00-18:00"));
        result.add(activity("sample-activity-2", city + " history museum", city, "Museum", 15, 90, "09:00-17:00"));
        result.add(activity("sample-activity-3", city + " food market experience", city, "Food", 35, 150, "10:00-20:00"));
        result.add(activity("sample-activity-4", city + " nature day trip", city, "Nature", 60, 480, "08:00-18:00"));
        return result;
    }

    private RestaurantOption restaurant(String id, String name, String city, String cuisine, double price, String hours) {
        RestaurantOption r = new RestaurantOption(id, name, city,
                PriceInfo.sample(price, "USD", PricingUnit.PER_PERSON), cuisine);
        r.setOpeningHours(hours);
        return r;
    }

    private ActivityOption activity(String id, String name, String city, String type, double price, int minutes, String hours) {
        ActivityOption a = new ActivityOption(id, name, city,
                PriceInfo.sample(price, "USD", PricingUnit.PER_PERSON), type);
        a.setDurationMinutes(minutes);
        a.setOpeningHours(hours);
        return a;
    }

    private LocalTime parseTime(String hhmm) {
        try { return LocalTime.parse(hhmm); } catch (Exception e) { return LocalTime.of(9, 0); }
    }
}
