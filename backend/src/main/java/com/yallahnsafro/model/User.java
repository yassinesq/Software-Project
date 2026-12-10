package com.yallahnsafro.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One user account, exactly as it is saved in data/db.json, with everything the user saved.
 *
 * We never save the password itself. We save:
 *  - salt:         random text that is different for every user,
 *  - passwordHash: the password mixed with the salt and scrambled (see AccountService).
 *
 * token: a long random secret the browser receives when the user logs in. The browser sends it
 * back with every "save" request, so the server knows which user is saving (see MyDataService).
 */
public class User {

    private String id;
    private String name;
    private String email;
    private String salt;
    private String passwordHash;
    private String createdAt;
    private String token;

    // What the user saved on the website:
    private List<Map<String, Object>> journeys = new ArrayList<>();   // trips saved from the Plan page
    private List<String> savedDestinations = new ArrayList<>();       // ♥ destinations, for example ["lisbon", "tokyo"]
    private Preferences preferences = new Preferences();              // travel preferences

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public List<Map<String, Object>> getJourneys() { return journeys; }
    public void setJourneys(List<Map<String, Object>> journeys) { this.journeys = journeys; }

    public List<String> getSavedDestinations() { return savedDestinations; }
    public void setSavedDestinations(List<String> savedDestinations) { this.savedDestinations = savedDestinations; }

    public Preferences getPreferences() { return preferences; }
    public void setPreferences(Preferences preferences) { this.preferences = preferences; }
}
