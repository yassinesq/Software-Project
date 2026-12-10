package com.yallahnsafro.model;

import java.util.ArrayList;
import java.util.List;

/**
 * One route the website offers, for example Casablanca (CMN) to Paris (CDG),
 * with its three fare options. Saved in data/db.json in the "flights" list.
 */
public class FlightRoute {

    private String id;            // for example "CMN-CDG"
    private String fromId;        // departure id used by the website, for example "casablanca"
    private String toId;          // destination id used by the website, for example "paris"
    private String fromCode;
    private String toCode;
    private String fromCity;
    private String toCity;
    private int distanceKm;
    private int typicalFareUSD;   // the "Most flexible" price, used for budget estimates
    private List<FareOption> options = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFromId() { return fromId; }
    public void setFromId(String fromId) { this.fromId = fromId; }

    public String getToId() { return toId; }
    public void setToId(String toId) { this.toId = toId; }

    public String getFromCode() { return fromCode; }
    public void setFromCode(String fromCode) { this.fromCode = fromCode; }

    public String getToCode() { return toCode; }
    public void setToCode(String toCode) { this.toCode = toCode; }

    public String getFromCity() { return fromCity; }
    public void setFromCity(String fromCity) { this.fromCity = fromCity; }

    public String getToCity() { return toCity; }
    public void setToCity(String toCity) { this.toCity = toCity; }

    public int getDistanceKm() { return distanceKm; }
    public void setDistanceKm(int distanceKm) { this.distanceKm = distanceKm; }

    public int getTypicalFareUSD() { return typicalFareUSD; }
    public void setTypicalFareUSD(int typicalFareUSD) { this.typicalFareUSD = typicalFareUSD; }

    public List<FareOption> getOptions() { return options; }
    public void setOptions(List<FareOption> options) { this.options = options; }
}
