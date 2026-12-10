package com.yallahnsafro.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yallahnsafro.model.LiveFlight;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Real flight prices from Duffel (https://duffel.com).
 *
 * We send ONE request:
 *   POST https://api.duffel.com/air/offer_requests?return_offers=true
 * with the route, the dates and the passengers, and Duffel answers with a list of "offers".
 *
 * The access token comes from the .env file (DUFFEL_ACCESS_TOKEN=...).
 * Without a token, isConfigured() is false and the website uses the fares from data/db.json.
 */
@Service
public class DuffelService {

    private static final String URL = "https://api.duffel.com/air/offer_requests?return_offers=true";
    private static final int MAX_OFFERS = 10;

    private final String accessToken;
    private final ObjectMapper jsonMapper = new ObjectMapper();

    // @Value reads DUFFEL_ACCESS_TOKEN from .env (or from the environment). Empty if it is missing.
    public DuffelService(@Value("${DUFFEL_ACCESS_TOKEN:}") String accessToken) {
        this.accessToken = accessToken.trim();
    }

    public boolean isConfigured() {
        return !accessToken.isEmpty();
    }

    /** Asks Duffel for round-trip offers. Dates look like "2027-01-20". */
    public List<LiveFlight> searchFlights(String origin, String destination,
                                         String departureDate, String returnDate, int adults) throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("Duffel-Version", "v2");
        headers.put("Accept", "application/json");
        headers.put("Accept-Encoding", "gzip");

        String requestJson = buildRequest(origin, destination, departureDate, returnDate, adults);
        String answer = HttpHelper.postJson(URL, headers, requestJson);
        return readOffers(answer);
    }

    /**
     * Builds the JSON Duffel expects:
     * { "data": { "slices": [ outbound, return ], "passengers": [ {"type":"adult"}, ... ],
     *             "cabin_class": "economy", "max_connections": 1 } }
     */
    String buildRequest(String origin, String destination, String departureDate, String returnDate, int adults) {
        ObjectNode data = jsonMapper.createObjectNode();

        ArrayNode slices = data.putArray("slices");
        ObjectNode outbound = slices.addObject();
        outbound.put("origin", origin);
        outbound.put("destination", destination);
        outbound.put("departure_date", departureDate);

        ObjectNode inbound = slices.addObject();
        inbound.put("origin", destination);
        inbound.put("destination", origin);
        inbound.put("departure_date", returnDate);

        ArrayNode passengers = data.putArray("passengers");
        for (int i = 0; i < adults; i++) {
            passengers.addObject().put("type", "adult");
        }
        data.put("cabin_class", "economy");
        data.put("max_connections", 1);

        ObjectNode root = jsonMapper.createObjectNode();
        root.set("data", data);
        return root.toString();
    }

    /** Turns Duffel's answer into LiveFlight objects, cheapest first. */
    public List<LiveFlight> readOffers(String answerJson) throws Exception {
        JsonNode offers = jsonMapper.readTree(answerJson).path("data").path("offers");
        List<LiveFlight> flights = new ArrayList<>();

        for (JsonNode offer : offers) {
            try {
                LiveFlight flight = readOneOffer(offer);
                addSortedByPrice(flights, flight);
            } catch (Exception e) {
                // One broken offer should not hide the others: skip it.
            }
        }

        // Keep only the cheapest offers.
        while (flights.size() > MAX_OFFERS) {
            flights.remove(flights.size() - 1);
        }
        if (flights.isEmpty()) {
            throw new Exception("Duffel returned no offers for this route and dates.");
        }
        return flights;
    }

    private LiveFlight readOneOffer(JsonNode offer) {
        // The outbound journey is the first "slice". It has one segment per flight leg.
        JsonNode segments = offer.path("slices").path(0).path("segments");
        JsonNode firstLeg = segments.path(0);
        JsonNode lastLeg = segments.path(segments.size() - 1);

        String departingAt = firstLeg.path("departing_at").asText();   // "2027-04-10T07:00:00"
        String arrivingAt = lastLeg.path("arriving_at").asText();

        LiveFlight flight = new LiveFlight();
        flight.setAirline(offer.path("owner").path("name").asText("Airline"));
        flight.setFrom(firstLeg.path("origin").path("iata_code").asText());
        flight.setTo(lastLeg.path("destination").path("iata_code").asText());
        flight.setDepartTime(departingAt.substring(11, 16));            // "07:00"
        flight.setArriveTime(arrivingAt.substring(11, 16));
        flight.setDuration(durationText(departingAt, arrivingAt));
        flight.setStops(segments.size() - 1);
        flight.setPrice(Double.parseDouble(offer.path("total_amount").asText()));   // for all passengers
        flight.setCurrency(offer.path("total_currency").asText());
        return flight;
    }

    /** "2027-04-10T07:00:00" to "2027-04-10T09:45:00" gives "2h 45m". */
    private String durationText(String start, String end) {
        long minutes = Duration.between(LocalDateTime.parse(start), LocalDateTime.parse(end)).toMinutes();
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours == 0) {
            return rest + "m";
        }
        if (rest == 0) {
            return hours + "h";
        }
        return hours + "h " + rest + "m";
    }

    /** Puts the flight at the right place so the list stays sorted from cheapest to most expensive. */
    private void addSortedByPrice(List<LiveFlight> flights, LiveFlight flight) {
        int position = 0;
        while (position < flights.size() && flights.get(position).getPrice() <= flight.getPrice()) {
            position++;
        }
        flights.add(position, flight);
    }
}
