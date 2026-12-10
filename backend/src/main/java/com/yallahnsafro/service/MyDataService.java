package com.yallahnsafro.service;

import com.yallahnsafro.model.Preferences;
import com.yallahnsafro.model.User;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Everything a logged-in user saves: trips (journeys), ♥ destinations and travel preferences.
 * All of it is stored inside the user's account in data/db.json.
 *
 * Every method starts by finding the user from their token. A wrong or missing token means
 * "not logged in" and throws an IllegalArgumentException.
 */
@Service
public class MyDataService {

    public static final int MAX_JOURNEYS = 50;

    private final JsonDatabase database;

    public MyDataService(JsonDatabase database) {
        this.database = database;
    }

    /** Finds the logged-in user, or throws if the token is wrong. */
    public User findUser(String token) {
        User user = database.findUserByToken(token);
        if (user == null) {
            throw new IllegalArgumentException("Please log in again.");
        }
        return user;
    }

    public User addJourney(String token, Map<String, Object> journey) throws IOException {
        User user = findUser(token);
        if (journey == null || journey.get("id") == null || journey.get("destId") == null) {
            throw new IllegalArgumentException("This trip is incomplete and could not be saved.");
        }
        if (user.getJourneys().size() >= MAX_JOURNEYS) {
            throw new IllegalArgumentException("You can save up to " + MAX_JOURNEYS + " trips. Delete one first.");
        }
        user.getJourneys().add(journey);
        database.save();
        return user;
    }

    public User deleteJourney(String token, String journeyId) throws IOException {
        User user = findUser(token);
        List<Map<String, Object>> kept = new ArrayList<>();
        for (Map<String, Object> journey : user.getJourneys()) {
            String id = String.valueOf(journey.get("id"));
            if (!id.equals(journeyId)) {
                kept.add(journey);
            }
        }
        user.setJourneys(kept);
        database.save();
        return user;
    }

    /** Replaces the list of ♥ destinations (the website always sends the whole list). */
    public User setSavedDestinations(String token, List<String> destinations) throws IOException {
        User user = findUser(token);
        List<String> clean = new ArrayList<>();
        if (destinations != null) {
            for (String id : destinations) {
                if (id != null && !id.isBlank() && !clean.contains(id)) {
                    clean.add(id);
                }
            }
        }
        user.setSavedDestinations(clean);
        database.save();
        return user;
    }

    public User setPreferences(String token, Preferences preferences) throws IOException {
        User user = findUser(token);
        if (preferences == null) {
            throw new IllegalArgumentException("No preferences were sent.");
        }
        if (preferences.getInterests() == null) {
            preferences.setInterests(new ArrayList<>());
        }
        user.setPreferences(preferences);
        database.save();
        return user;
    }
}
