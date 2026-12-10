package com.yallahnsafro.model;

/**
 * One fare on a route, for example "Best value: 2 stops via MAD, $217".
 * Saved in data/db.json inside a FlightRoute.
 */
public class FareOption {

    private String tag;          // "Best value", "Most flexible" or "Fastest"
    private int stops;           // 0 = non-stop
    private String airline;
    private String via;          // connecting airport, empty for non-stop flights
    private double durationHrs;
    private String departure;    // departure time, for example "08:35"
    private int priceUSD;        // round trip, economy, per person

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public int getStops() { return stops; }
    public void setStops(int stops) { this.stops = stops; }

    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }

    public String getVia() { return via; }
    public void setVia(String via) { this.via = via; }

    public double getDurationHrs() { return durationHrs; }
    public void setDurationHrs(double durationHrs) { this.durationHrs = durationHrs; }

    public String getDeparture() { return departure; }
    public void setDeparture(String departure) { this.departure = departure; }

    public int getPriceUSD() { return priceUSD; }
    public void setPriceUSD(int priceUSD) { this.priceUSD = priceUSD; }
}
