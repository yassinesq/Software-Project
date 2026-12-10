package com.yallahnsafro.provider;

import com.yallahnsafro.model.TripPlan;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * What we are searching for: the trip, in the shape providers need.
 * Built from a TripPlan (fromTrip) plus the airport codes the plan does not store.
 */
public class SearchCriteria {
    private String originAirport;        // code, for example "CMN"
    private String destinationAirport;   // code, for example "CDG"
    private String destinationCity;      // for example "Paris"
    private String destinationCountry;   // code, for example "FR"
    private LocalDate startDate;
    private LocalDate endDate;
    private int travelers;
    private String currency;
    private String guestNationality;     // code, for example "MA"

    public SearchCriteria(String originAirport, String destinationAirport, String destinationCity,
                          String destinationCountry, LocalDate startDate, LocalDate endDate,
                          int travelers, String currency, String guestNationality) {
        this.originAirport = originAirport;
        this.destinationAirport = destinationAirport;
        this.destinationCity = destinationCity;
        this.destinationCountry = destinationCountry;
        this.startDate = startDate;
        this.endDate = endDate;
        this.travelers = travelers;
        this.currency = currency;
        this.guestNationality = guestNationality;
    }

    public static SearchCriteria fromTrip(TripPlan trip, String originAirport, String destinationAirport,
                                          String destinationCountry, String guestNationality) {
        return new SearchCriteria(originAirport, destinationAirport, trip.getDestination(), destinationCountry,
                trip.getStartDate(), trip.getEndDate(), trip.getNumberOfTravelers(),
                trip.getPreferences().getCurrency(), guestNationality);
    }

    public int nights() {
        if (startDate == null || endDate == null) return 0;
        return (int) ChronoUnit.DAYS.between(startDate, endDate);
    }

    public String getOriginAirport() { return originAirport; }
    public String getDestinationAirport() { return destinationAirport; }
    public String getDestinationCity() { return destinationCity; }
    public String getDestinationCountry() { return destinationCountry; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getTravelers() { return travelers; }
    public String getCurrency() { return currency; }
    public String getGuestNationality() { return guestNationality; }
}
