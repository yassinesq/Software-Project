package com.yallahnsafro.controller;

import com.yallahnsafro.model.MyDataRequest;
import com.yallahnsafro.model.User;
import com.yallahnsafro.service.MyDataService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The URLs for what a logged-in user saves (used by js/main.js → YN.myData):
 *
 *   GET  /api/my-data?token=...        → load everything the user saved
 *   POST /api/my-data/journeys         { token, journey }            → save a trip
 *   POST /api/my-data/journeys/delete  { token, journeyId }          → delete a trip
 *   POST /api/my-data/destinations     { token, savedDestinations }  → ♥ destinations
 *   POST /api/my-data/preferences      { token, preferences }        → travel preferences
 *
 * Every answer contains the user's up-to-date data:
 *   { "ok": true, "journeys": [...], "savedDestinations": [...], "preferences": {...} }
 * or, when something is wrong:
 *   { "ok": false, "error": "a message to show the user" }
 */
@RestController
@RequestMapping("/api/my-data")
public class MyDataController {

    private final MyDataService myData;

    public MyDataController(MyDataService myData) {
        this.myData = myData;
    }

    @GetMapping
    public Map<String, Object> load(@RequestParam(defaultValue = "") String token) {
        try {
            return answer(myData.findUser(token));
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/journeys")
    public Map<String, Object> addJourney(@RequestBody MyDataRequest request) {
        try {
            return answer(myData.addJourney(request.getToken(), request.getJourney()));
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/journeys/delete")
    public Map<String, Object> deleteJourney(@RequestBody MyDataRequest request) {
        try {
            return answer(myData.deleteJourney(request.getToken(), request.getJourneyId()));
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/destinations")
    public Map<String, Object> saveDestinations(@RequestBody MyDataRequest request) {
        try {
            return answer(myData.setSavedDestinations(request.getToken(), request.getSavedDestinations()));
        } catch (Exception e) {
            return problem(e);
        }
    }

    @PostMapping("/preferences")
    public Map<String, Object> savePreferences(@RequestBody MyDataRequest request) {
        try {
            return answer(myData.setPreferences(request.getToken(), request.getPreferences()));
        } catch (Exception e) {
            return problem(e);
        }
    }

    // ---------- helpers that build the JSON answers ----------

    private Map<String, Object> answer(User user) {
        Map<String, Object> answer = new HashMap<>();
        answer.put("ok", true);
        answer.put("journeys", user.getJourneys());
        answer.put("savedDestinations", user.getSavedDestinations());
        answer.put("preferences", user.getPreferences());
        return answer;
    }

    private Map<String, Object> problem(Exception e) {
        Map<String, Object> answer = new HashMap<>();
        answer.put("ok", false);
        if (e instanceof IllegalArgumentException) {
            answer.put("error", e.getMessage());
        } else {
            System.out.println("My data error: " + e);
            answer.put("error", "Something went wrong on the server. Please try again.");
        }
        return answer;
    }
}
