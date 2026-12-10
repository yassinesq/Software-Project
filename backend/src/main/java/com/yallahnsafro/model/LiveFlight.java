package com.yallahnsafro.model;

/**
 * A real flight offer from Duffel, in the shape the website expects
 * (see js/api.js, function fetchFlights).
 */
public class LiveFlight {

    private String airline;
    private String from;          // airport code, for example "CMN"
    private String to;            // airport code, for example "CDG"
    private String departTime;    // "08:35"
    private String arriveTime;    // "11:20"
    private String duration;      // "2h 45m"
    private int stops;
    private double price;         // total for ALL travelers (the website divides it per person)
    private String currency;
    private String label = "Live · Duffel";

    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }

    public String getFrom() { return from; }
    public void setFrom(String from) { this.from = from; }

    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }

    public String getDepartTime() { return departTime; }
    public void setDepartTime(String departTime) { this.departTime = departTime; }

    public String getArriveTime() { return arriveTime; }
    public void setArriveTime(String arriveTime) { this.arriveTime = arriveTime; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public int getStops() { return stops; }
    public void setStops(int stops) { this.stops = stops; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
