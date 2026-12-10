package com.yallahnsafro.provider;

import com.yallahnsafro.model.FlightOption;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.PricingUnit;
import com.yallahnsafro.model.LiveFlight;
import com.yallahnsafro.service.DuffelService;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Adapter: turns the Duffel service of this app into a FlightProvider.
 * DuffelService does the HTTP work and returns LiveFlight objects;
 * this class translates them into the domain model (FlightOption with a labeled price).
 */
@Component
public class DuffelFlightProvider implements FlightProvider {
    private final DuffelService duffel;

    public DuffelFlightProvider(DuffelService duffel) { this.duffel = duffel; }

    @Override public String name() { return "Duffel"; }

    public boolean isConfigured() { return duffel.isConfigured(); }

    @Override
    public List<FlightOption> searchFlights(SearchCriteria c) throws ProviderException {
        if (!duffel.isConfigured()) throw new ProviderException("Duffel not configured (no DUFFEL_ACCESS_TOKEN).");
        try {
            List<LiveFlight> live = duffel.searchFlights(c.getOriginAirport(), c.getDestinationAirport(),
                    String.valueOf(c.getStartDate()), String.valueOf(c.getEndDate()), Math.max(1, c.getTravelers()));
            List<FlightOption> result = new ArrayList<>();
            int n = 1;
            for (LiveFlight f : live) {
                LocalDateTime dep = LocalDateTime.of(c.getStartDate(), parseTime(f.getDepartTime()));
                LocalDateTime arr = LocalDateTime.of(c.getStartDate(), parseTime(f.getArriveTime()));
                if (!arr.isAfter(dep)) arr = arr.plusHours(3); // overnight or missing time: keep it simple
                // Duffel's price is the total for all travelers -> PER_GROUP.
                PriceInfo price = PriceInfo.live(f.getPrice(), f.getCurrency(), PricingUnit.PER_GROUP, "Duffel");
                result.add(new FlightOption("duffel-" + (n++), f.getAirline() + " " + f.getFrom() + " → " + f.getTo(),
                        f.getTo(), price, f.getAirline(), "", f.getFrom(), f.getTo(), dep, arr, f.getStops()));
            }
            return result;
        } catch (ProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new ProviderException("Duffel search failed: " + e.getMessage(), e);
        }
    }

    private LocalTime parseTime(String hhmm) {
        try { return LocalTime.parse(hhmm); } catch (Exception e) { return LocalTime.of(9, 0); }
    }
}
