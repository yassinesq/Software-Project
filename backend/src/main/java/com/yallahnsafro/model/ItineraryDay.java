package com.yallahnsafro.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** One day of an itinerary: a date and its items, in order. */
public class ItineraryDay {
    private int dayNumber;
    private LocalDate date;
    private String notes;
    private final List<ItineraryItem> items = new ArrayList<>();
    private Itinerary owner;   // the itinerary this day belongs to (to update its "last edited" time)

    public ItineraryDay(int dayNumber, LocalDate date) {
        this.dayNumber = dayNumber;
        this.date = date;
    }

    public void addItem(ItineraryItem item) {
        item.setPosition(items.size());
        items.add(item);
        markEdited();
    }

    public boolean removeItem(String itemId) {
        boolean removed = items.removeIf(i -> i.getItemId().equals(itemId));
        if (removed) { renumber(); markEdited(); }
        return removed;
    }

    /** Move an item to a new position inside the day (the drag & drop of the website, FR4). */
    public void moveItem(String itemId, int newIndex) {
        Optional<ItineraryItem> found = getItem(itemId);
        if (found.isEmpty()) return;
        ItineraryItem item = found.get();
        items.remove(item);
        int index = Math.max(0, Math.min(newIndex, items.size()));
        items.add(index, item);
        renumber();
        markEdited();
    }

    public void editItem(String itemId, String title, String notes) {
        getItem(itemId).ifPresent(i -> { i.editDetails(title, notes); markEdited(); });
    }

    /** Sort the items by their position numbers and renumber them 0, 1, 2, ... */
    public void reorderItems() {
        items.sort(Comparator.comparingInt(ItineraryItem::getPosition));
        renumber();
        markEdited();
    }

    private void renumber() { for (int i = 0; i < items.size(); i++) items.get(i).setPosition(i); }
    private void markEdited() { if (owner != null) owner.markEdited(); }
    void setOwner(Itinerary owner) { this.owner = owner; }

    public Optional<ItineraryItem> getItem(String itemId) {
        return items.stream().filter(i -> i.getItemId().equals(itemId)).findFirst();
    }

    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; markEdited(); }
    public List<ItineraryItem> getItems() { return items; }
}
