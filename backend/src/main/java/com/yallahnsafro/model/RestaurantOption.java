package com.yallahnsafro.model;

import java.time.LocalTime;

/** A restaurant suggestion. Opening hours are kept as an OpeningHours object. */
public class RestaurantOption extends TravelOption {
    private String cuisine;
    private OpeningHours openingHours;   // null = unknown

    public RestaurantOption(String id, String name, String location, PriceInfo price, String cuisine) {
        super(id, name, location, price);
        this.cuisine = cuisine;
    }

    @Override public ItemCategory getCategory() { return ItemCategory.RESTAURANT; }

    public boolean isOpenAt(LocalTime time) { return openingHours == null || openingHours.isOpenAt(time); }
    public String getAddress() { return getLocation(); }
    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }
    public String getOpeningHours() { return openingHours == null ? null : openingHours.toString(); }
    public void setOpeningHours(String hours) { this.openingHours = OpeningHours.parse(hours); }
}
