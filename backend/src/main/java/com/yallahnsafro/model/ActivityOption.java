package com.yallahnsafro.model;

import java.time.LocalTime;

/** An activity / attraction suggestion, for example a museum or a guided tour. */
public class ActivityOption extends TravelOption {
    private String activityType;      // for example "Museum", "Tour", "Beach"
    private Integer durationMinutes;  // can be empty (null)
    private OpeningHours openingHours;

    public ActivityOption(String id, String name, String location, PriceInfo price, String activityType) {
        super(id, name, location, price);
        this.activityType = activityType;
    }

    @Override public ItemCategory getCategory() { return ItemCategory.ACTIVITY; }

    public boolean isAvailableAt(LocalTime time) { return openingHours == null || openingHours.isOpenAt(time); }

    /** True if this activity matches one interest of the traveler (used to rank suggestions). */
    public boolean matchesInterest(String interest) {
        if (interest == null) return false;
        String i = interest.toLowerCase();
        return (activityType != null && activityType.toLowerCase().contains(i))
                || getName().toLowerCase().contains(i);
    }

    public String getAddress() { return getLocation(); }
    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getOpeningHours() { return openingHours == null ? null : openingHours.toString(); }
    public void setOpeningHours(String hours) { this.openingHours = OpeningHours.parse(hours); }
}
