package com.yallahnsafro.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The generated day-by-day plan of a trip: a list of ItineraryDay. */
public class Itinerary {
    private String itineraryId;
    private LocalDateTime generatedAt = LocalDateTime.now();
    private LocalDateTime lastEditedAt = LocalDateTime.now();
    private final List<ItineraryDay> days = new ArrayList<>();

    public Itinerary(String itineraryId) { this.itineraryId = itineraryId; }

    public void addDay(ItineraryDay day) {
        day.setOwner(this);
        days.add(day);
        markEdited();
    }

    public Optional<ItineraryDay> getDay(int number) {
        return days.stream().filter(d -> d.getDayNumber() == number).findFirst();
    }

    /** Diagram API: view the days of this itinerary. */
    public List<ItineraryDay> view() { return days; }

    /** All items of all days, in order. */
    public List<ItineraryItem> allItems() {
        List<ItineraryItem> all = new ArrayList<>();
        for (ItineraryDay day : days) all.addAll(day.getItems());
        return all;
    }

    void markEdited() { lastEditedAt = LocalDateTime.now(); }

    public String getItineraryId() { return itineraryId; }
    public void setItineraryId(String itineraryId) { this.itineraryId = itineraryId; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public LocalDateTime getLastEditedAt() { return lastEditedAt; }
    public List<ItineraryDay> getDays() { return days; }
}
