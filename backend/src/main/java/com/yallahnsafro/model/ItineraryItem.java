package com.yallahnsafro.model;

import java.time.LocalTime;

/**
 * One line inside one day of an itinerary: "10:00 — Visit the museum".
 * It can point to a TravelOption (the suggestion it came from) and the traveler
 * can override its price with his own (FR20, labeled USER_ENTERED).
 */
public class ItineraryItem {
    private String itemId;
    private String title;
    private String notes;
    private LocalTime startTime;
    private LocalTime endTime;
    private int position;            // order inside the day: 0, 1, 2, ...
    private TravelOption option;     // the suggestion behind this item (can be null)
    private PriceInfo userPrice;     // traveler's own price, if he typed one

    public ItineraryItem(String itemId, String title) {
        this.itemId = itemId;
        this.title = title;
    }

    public void editDetails(String title, String notes) { this.title = title; this.notes = notes; }
    public void moveTo(int position) { this.position = position; }

    /** The price that counts: the user's own price if he gave one, else the option's price. */
    public PriceInfo effectivePrice() {
        if (userPrice != null) return userPrice;
        return option == null ? null : option.getPrice();
    }

    public ItemCategory category() {
        return option == null ? ItemCategory.OTHER : option.getCategory();
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setTimes(LocalTime start, LocalTime end) { this.startTime = start; this.endTime = end; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public TravelOption getOption() { return option; }
    public void setOption(TravelOption option) { this.option = option; }
    public PriceInfo getUserPrice() { return userPrice; }
    public void setUserPrice(PriceInfo userPrice) { this.userPrice = userPrice; }
}
