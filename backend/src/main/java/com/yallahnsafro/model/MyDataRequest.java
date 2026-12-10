package com.yallahnsafro.model;

import java.util.List;
import java.util.Map;

/**
 * What the website sends when the user saves something (see MyDataController).
 * The token says WHO is saving. Only the fields needed for that request are filled in, for example:
 *
 *   save a trip:         { "token": "...", "journey": { ...the whole trip... } }
 *   delete a trip:       { "token": "...", "journeyId": "j1765330000000" }
 *   saved destinations:  { "token": "...", "savedDestinations": ["lisbon", "tokyo"] }
 *   preferences:         { "token": "...", "preferences": { "currency": "EUR", ... } }
 */
public class MyDataRequest {

    private String token;
    private Map<String, Object> journey;   // a trip is a big JSON object; a Map can hold any JSON object
    private String journeyId;
    private List<String> savedDestinations;
    private Preferences preferences;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Map<String, Object> getJourney() { return journey; }
    public void setJourney(Map<String, Object> journey) { this.journey = journey; }

    public String getJourneyId() { return journeyId; }
    public void setJourneyId(String journeyId) { this.journeyId = journeyId; }

    public List<String> getSavedDestinations() { return savedDestinations; }
    public void setSavedDestinations(List<String> savedDestinations) { this.savedDestinations = savedDestinations; }

    public Preferences getPreferences() { return preferences; }
    public void setPreferences(Preferences preferences) { this.preferences = preferences; }
}
