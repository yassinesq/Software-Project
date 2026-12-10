package com.yallahnsafro.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** What the traveler wants: a budget, a currency, interests, activities, preferred times (FR2). */
public class TravelPreferences {
    private BigDecimal maximumBudget;
    private String currency;
    private final List<String> interests = new ArrayList<>();
    private final List<String> activities = new ArrayList<>();
    private final List<String> preferredTimeSlots = new ArrayList<>();

    public TravelPreferences(BigDecimal maximumBudget, String currency) {
        this.maximumBudget = maximumBudget;
        this.currency = currency;
    }

    public void updateBudget(BigDecimal amount) { this.maximumBudget = amount; }
    public void addInterest(String value) { addUnique(interests, value); }
    public void removeInterest(String value) { interests.removeIf(i -> i.equalsIgnoreCase(value)); }
    public void addActivity(String value) { addUnique(activities, value); }
    public void removeActivity(String value) { activities.removeIf(a -> a.equalsIgnoreCase(value)); }
    public void addTimeSlot(String value) { addUnique(preferredTimeSlots, value); }
    public void updateTimeSlots(List<String> slots) {
        preferredTimeSlots.clear();
        if (slots != null) slots.forEach(this::addTimeSlot);
    }

    private void addUnique(List<String> list, String value) {
        if (value == null || value.isBlank()) return;
        for (String s : list) if (s.equalsIgnoreCase(value)) return;
        list.add(value);
    }

    public BigDecimal getMaximumBudget() { return maximumBudget; }
    public void setMaximumBudget(BigDecimal maximumBudget) { this.maximumBudget = maximumBudget; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public List<String> getInterests() { return interests; }
    public List<String> getActivities() { return activities; }
    public List<String> getPreferredTimeSlots() { return preferredTimeSlots; }
}
