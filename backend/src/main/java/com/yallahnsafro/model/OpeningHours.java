package com.yallahnsafro.model;

import java.time.LocalTime;

/**
 * Opening hours of a restaurant or an activity, kept as a simple range like "09:00-18:00".
 * isOpenAt(time) answers the only question we need: is it open at that time?
 */
public class OpeningHours {
    private final LocalTime opensAt;
    private final LocalTime closesAt;
    private final String text;

    private OpeningHours(LocalTime opensAt, LocalTime closesAt, String text) {
        this.opensAt = opensAt;
        this.closesAt = closesAt;
        this.text = text;
    }

    /** Build from text like "09:00-18:00". Returns null if the text is empty. */
    public static OpeningHours parse(String text) {
        if (text == null || text.isBlank()) return null;
        String[] parts = text.trim().split("-");
        if (parts.length != 2) return new OpeningHours(null, null, text);
        try {
            return new OpeningHours(LocalTime.parse(parts[0].trim()), LocalTime.parse(parts[1].trim()), text);
        } catch (Exception e) {
            return new OpeningHours(null, null, text);
        }
    }

    public boolean isOpenAt(LocalTime time) {
        if (opensAt == null || closesAt == null || time == null) return true; // unknown hours = assume open
        return !time.isBefore(opensAt) && time.isBefore(closesAt);
    }

    @Override public String toString() { return text; }
}
