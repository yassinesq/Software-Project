package com.yallahnsafro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yallahnsafro.model.Preferences;
import com.yallahnsafro.model.User;
import com.yallahnsafro.service.AccountService;
import com.yallahnsafro.service.JsonDatabase;
import com.yallahnsafro.service.MyDataService;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks that trips, ♥ destinations and preferences are saved in the JSON file. */
class MyDataServiceTest {

    private File newEmptyDatabaseFile() throws Exception {
        File file = File.createTempFile("test-db", ".json");
        file.delete();
        file.deleteOnExit();
        return file;
    }

    private Map<String, Object> trip(String id, String destination) {
        Map<String, Object> journey = new HashMap<>();
        journey.put("id", id);
        journey.put("destId", destination);
        journey.put("city", "Lisbon");
        return journey;
    }

    @Test
    void savedTripsAreWrittenToTheFileAndSurviveARestart() throws Exception {
        File file = newEmptyDatabaseFile();
        JsonDatabase database = new JsonDatabase(file.getPath());
        User user = new AccountService(database).signUp("Salma", "salma@example.com", "secret1");
        new MyDataService(database).addJourney(user.getToken(), trip("j1", "lisbon"));

        assertTrue(Files.readString(file.toPath()).contains("\"j1\""));

        // Read the file again, like after a restart.
        MyDataService afterRestart = new MyDataService(new JsonDatabase(file.getPath()));
        List<Map<String, Object>> journeys = afterRestart.findUser(user.getToken()).getJourneys();
        assertEquals(1, journeys.size());
        assertEquals("lisbon", journeys.get(0).get("destId"));
    }

    @Test
    void deletingATripRemovesOnlyThatTrip() throws Exception {
        JsonDatabase database = new JsonDatabase(newEmptyDatabaseFile().getPath());
        User user = new AccountService(database).signUp("Salma", "salma@example.com", "secret1");
        MyDataService myData = new MyDataService(database);
        myData.addJourney(user.getToken(), trip("j1", "lisbon"));
        myData.addJourney(user.getToken(), trip("j2", "tokyo"));

        myData.deleteJourney(user.getToken(), "j1");

        assertEquals(1, user.getJourneys().size());
        assertEquals("j2", user.getJourneys().get(0).get("id"));
    }

    @Test
    void savedDestinationsAndPreferencesAreKept() throws Exception {
        JsonDatabase database = new JsonDatabase(newEmptyDatabaseFile().getPath());
        User user = new AccountService(database).signUp("Salma", "salma@example.com", "secret1");
        MyDataService myData = new MyDataService(database);

        List<String> hearts = new ArrayList<>();
        hearts.add("lisbon");
        hearts.add("lisbon");   // a duplicate is ignored
        hearts.add("tokyo");
        myData.setSavedDestinations(user.getToken(), hearts);

        Preferences preferences = new Preferences();
        preferences.setCurrency("EUR");
        preferences.setStyle("luxury");
        myData.setPreferences(user.getToken(), preferences);

        assertEquals(2, user.getSavedDestinations().size());
        assertEquals("EUR", user.getPreferences().getCurrency());
        assertEquals("luxury", user.getPreferences().getStyle());
    }

    @Test
    void eachUserOnlySeesTheirOwnTrips() throws Exception {
        JsonDatabase database = new JsonDatabase(newEmptyDatabaseFile().getPath());
        AccountService accounts = new AccountService(database);
        User salma = accounts.signUp("Salma", "salma@example.com", "secret1");
        User youssef = accounts.signUp("Youssef", "youssef@example.com", "secret2");
        MyDataService myData = new MyDataService(database);

        myData.addJourney(salma.getToken(), trip("j1", "lisbon"));

        assertEquals(1, myData.findUser(salma.getToken()).getJourneys().size());
        assertEquals(0, myData.findUser(youssef.getToken()).getJourneys().size());
    }

    @Test
    void aWrongTokenCannotSaveAnything() throws Exception {
        MyDataService myData = new MyDataService(new JsonDatabase(newEmptyDatabaseFile().getPath()));
        assertThrows(IllegalArgumentException.class, () -> myData.addJourney("wrong-token", trip("j1", "lisbon")));
        assertThrows(IllegalArgumentException.class, () -> myData.findUser(""));
    }
}
