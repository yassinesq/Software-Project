package com.yallahnsafro.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A real hotel price from LiteAPI, in the shape the website expects
 * (see js/api.js, function fetchHotels).
 */
public class LiveHotel {

    private String id;
    private String name;
    private String area;
    private Double rating;        // star rating, can be empty (null)
    private double pricePerNight; // for the whole group (all rooms)
    private double total;         // pricePerNight × number of nights
    private String currency;
    private List<String> amenities = new ArrayList<>();  // LiteAPI does not send these; the website adds its own
    private String img;           // empty: the website keeps its own photo
    private String label = "Live · LiteAPI";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public double getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(double pricePerNight) { this.pricePerNight = pricePerNight; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public List<String> getAmenities() { return amenities; }
    public void setAmenities(List<String> amenities) { this.amenities = amenities; }

    public String getImg() { return img; }
    public void setImg(String img) { this.img = img; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
