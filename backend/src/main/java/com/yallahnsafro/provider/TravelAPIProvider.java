package com.yallahnsafro.provider;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.RestaurantOption;
import com.yallahnsafro.model.TravelOption;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The single provider facade from the class diagram: one object with every search
 * method. Inside, the work is delegated to the three provider interfaces
 * (flights / hotels / places) — today Duffel, LiteAPI and the sample provider.
 */
@Component
public class TravelAPIProvider {
    private final FlightProvider flights;
    private final HotelProvider hotels;
    private final PlacesProvider places;
    private final String providerName;
    private final String endpoint;

    @org.springframework.beans.factory.annotation.Autowired
    public TravelAPIProvider(DuffelFlightProvider flights, LiteApiHotelProvider hotels, SampleDataProvider places) {
        this.flights = flights;
        this.hotels = hotels;
        this.places = places;
        this.providerName = "Duffel + LiteAPI";
        this.endpoint = "https://api.duffel.com, https://api.liteapi.travel";
    }

    /** For tests and manual wiring: build the facade over any three providers. */
    public TravelAPIProvider(String providerName, String endpoint,
                             FlightProvider flights, HotelProvider hotels, PlacesProvider places) {
        this.providerName = providerName;
        this.endpoint = endpoint;
        this.flights = flights;
        this.hotels = hotels;
        this.places = places;
    }

    public boolean isAvailable() { return flights != null || hotels != null || places != null; }
    public String getProviderName() { return providerName; }
    public String getEndpoint() { return endpoint; }

    public List<FlightOption> searchFlights(SearchCriteria c) throws ProviderException {
        return flights == null ? List.of() : flights.searchFlights(c);
    }

    public List<HotelOption> searchHotels(SearchCriteria c) throws ProviderException {
        return hotels == null ? List.of() : hotels.searchHotels(c);
    }

    public List<RestaurantOption> searchRestaurants(SearchCriteria c) throws ProviderException {
        return places == null ? List.of() : places.searchRestaurants(c);
    }

    public List<ActivityOption> searchActivities(SearchCriteria c) throws ProviderException {
        return places == null ? List.of() : places.searchActivities(c);
    }

    /** The labeled price of every option found for this search. */
    public List<PriceInfo> fetchPrices(SearchCriteria c) throws ProviderException {
        List<TravelOption> all = new ArrayList<>();
        all.addAll(searchFlights(c));
        all.addAll(searchHotels(c));
        all.addAll(searchRestaurants(c));
        all.addAll(searchActivities(c));
        List<PriceInfo> prices = new ArrayList<>();
        for (TravelOption o : all) if (o.getPrice() != null) prices.add(o.getPrice());
        return prices;
    }
}
