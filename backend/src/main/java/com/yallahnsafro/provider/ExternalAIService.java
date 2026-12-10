package com.yallahnsafro.provider;

import com.yallahnsafro.model.Itinerary;
import com.yallahnsafro.model.TripPlan;
import com.yallahnsafro.service.SearchResult;

/**
 * Optional external AI service from the class diagram.
 * Diagram note: "External AI is optional; if unavailable, the planner uses
 * rule-based fallback." This build has NO AI endpoint configured, so
 * isAvailable() is false and the ItineraryPlanner always uses its rules.
 */
public class ExternalAIService {
    private final String modelName;
    private final String endpoint;
    private final boolean available;

    public ExternalAIService(String modelName, String endpoint, boolean available) {
        this.modelName = modelName;
        this.endpoint = endpoint;
        this.available = available;
    }

    /** The default: no AI configured in this build. */
    public static ExternalAIService notConfigured() { return new ExternalAIService(null, null, false); }

    public boolean isAvailable() { return available && endpoint != null && !endpoint.isBlank(); }
    public String getModelName() { return modelName; }
    public String getEndpoint() { return endpoint; }

    /** Ask the AI for a schedule. Returns null when unavailable — the planner then uses its rules. */
    public Itinerary proposeSchedule(TripPlan plan, SearchResult options) {
        if (!isAvailable()) return null;
        return null; // no AI backend wired in this build
    }
}
