package com.yallahnsafro.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yallahnsafro.model.LiveHotel;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Real hotel prices from LiteAPI (https://liteapi.travel).
 *
 * Two requests:
 *   1. GET  /data/hotels?countryCode=FR&cityName=Paris  → the list of hotels in the city
 *   2. POST /hotels/rates  with those hotel ids         → the prices for our dates
 *
 * The key comes from the .env file (LITEAPI_API_KEY=...).
 * Without a key, isConfigured() is false and the website uses its own hotel estimates.
 */
@Service
public class LiteApiService {

    private static final String BASE_URL = "https://api.liteapi.travel/v3.0";
    private static final int HOTELS_TO_PRICE = 20;
    private static final int MAX_RESULTS = 8;

    private final String apiKey;
    private final ObjectMapper jsonMapper = new ObjectMapper();

    public LiteApiService(@Value("${LITEAPI_API_KEY:}") String apiKey) {
        this.apiKey = apiKey.trim();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /** Same search, with two adults per room. */
    public List<LiveHotel> searchHotels(String city, String countryCode, String checkIn, String checkOut,
                                        int adults, String currency) throws Exception {
        return searchHotels(city, countryCode, checkIn, checkOut, adults, (adults + 1) / 2, currency);
    }

    /**
     * Dates look like "2027-01-20". countryCode is 2 letters, for example "FR".
     * The prices returned are for ALL the rooms together (pricePerNight and total).
     */
    public List<LiveHotel> searchHotels(String city, String countryCode, String checkIn, String checkOut,
                                        int adults, int rooms, String currency) throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-API-Key", apiKey);
        headers.put("Accept", "application/json");

        // Step 1: which hotels are in this city?
        String listUrl = BASE_URL + "/data/hotels?countryCode=" + countryCode
                + "&cityName=" + URLEncoder.encode(city, StandardCharsets.UTF_8)
                + "&limit=" + HOTELS_TO_PRICE;
        Map<String, LiveHotel> hotels = readHotelList(HttpHelper.get(listUrl, headers), city);
        if (hotels.isEmpty()) {
            throw new Exception("LiteAPI has no hotels for " + city + ".");
        }

        // Step 2: what do they cost for our dates?
        String ratesJson = buildRatesRequest(new ArrayList<>(hotels.keySet()), checkIn, checkOut, adults, rooms, currency, countryCode);
        String ratesAnswer = HttpHelper.postJson(BASE_URL + "/hotels/rates", headers, ratesJson);
        int nights = numberOfNights(checkIn, checkOut);
        return readRates(ratesAnswer, hotels, nights);
    }

    /** Reads step 1. Returns the hotels by id; their prices are filled in later by readRates. */
    public Map<String, LiveHotel> readHotelList(String answerJson, String city) throws Exception {
        Map<String, LiveHotel> hotels = new HashMap<>();
        for (JsonNode item : jsonMapper.readTree(answerJson).path("data")) {
            String id = item.path("id").asText("");
            if (id.isEmpty()) {
                continue;
            }
            LiveHotel hotel = new LiveHotel();
            hotel.setId(id);
            hotel.setName(item.path("name").asText("Hotel"));
            hotel.setArea(item.path("address").asText(city));
            double stars = item.path("stars").asDouble(-1);
            if (stars >= 0 && stars <= 5) {
                hotel.setRating(stars);
            }
            hotels.put(id, hotel);
        }
        return hotels;
    }

    /** Builds the JSON for step 2. The adults are shared out over the rooms (every room gets at least 1). */
    String buildRatesRequest(List<String> hotelIds, String checkIn, String checkOut,
                             int adults, int rooms, String currency, String nationality) {
        ObjectNode root = jsonMapper.createObjectNode();
        ArrayNode ids = root.putArray("hotelIds");
        for (String id : hotelIds) {
            ids.add(id);
        }
        root.put("checkin", checkIn);
        root.put("checkout", checkOut);
        root.put("currency", currency);
        root.put("guestNationality", nationality);

        ArrayNode occupancies = root.putArray("occupancies");
        int roomCount = Math.max(1, Math.min(rooms, adults));
        for (int room = 0; room < roomCount; room++) {
            // 5 adults in 2 rooms -> 3 + 2
            int adultsInThisRoom = adults / roomCount + (room < adults % roomCount ? 1 : 0);
            occupancies.addObject().put("adults", adultsInThisRoom);
        }
        return root.toString();
    }

    /** Reads step 2: keeps the cheapest room of each hotel, then returns the cheapest hotels first. */
    public List<LiveHotel> readRates(String answerJson, Map<String, LiveHotel> hotels, int nights) throws Exception {
        List<LiveHotel> withPrice = new ArrayList<>();

        for (JsonNode item : jsonMapper.readTree(answerJson).path("data")) {
            LiveHotel hotel = hotels.get(item.path("hotelId").asText());
            if (hotel == null) {
                continue;
            }
            for (JsonNode roomType : item.path("roomTypes")) {
                double roomTotal = roomTypeTotal(roomType);
                if (roomTotal <= 0) {
                    continue;
                }
                double perNight = round2(roomTotal / nights);
                boolean firstPrice = hotel.getPricePerNight() == 0;
                if (firstPrice || perNight < hotel.getPricePerNight()) {
                    hotel.setPricePerNight(perNight);
                    hotel.setTotal(round2(perNight * nights));
                    hotel.setCurrency(roomTypeCurrency(roomType));
                }
            }
            if (hotel.getPricePerNight() > 0 && !withPrice.contains(hotel)) {
                addSortedByPrice(withPrice, hotel);
            }
        }

        while (withPrice.size() > MAX_RESULTS) {
            withPrice.remove(withPrice.size() - 1);
        }
        if (withPrice.isEmpty()) {
            throw new Exception("LiteAPI returned no available rooms for these dates.");
        }
        return withPrice;
    }

    /** Total price of a room type: "offerRetailRate", or else the sum of its rates. 0 if unknown. */
    private double roomTypeTotal(JsonNode roomType) {
        JsonNode offer = roomType.path("offerRetailRate");
        if (offer.hasNonNull("amount")) {
            return offer.path("amount").asDouble();
        }
        double sum = 0;
        for (JsonNode rate : roomType.path("rates")) {
            JsonNode total = rate.path("retailRate").path("total").path(0);
            if (!total.hasNonNull("amount")) {
                return 0;
            }
            sum = sum + total.path("amount").asDouble();
        }
        return sum;
    }

    private String roomTypeCurrency(JsonNode roomType) {
        JsonNode offer = roomType.path("offerRetailRate");
        if (offer.hasNonNull("currency")) {
            return offer.path("currency").asText();
        }
        return roomType.path("rates").path(0).path("retailRate").path("total").path(0).path("currency").asText();
    }

    private int numberOfNights(String checkIn, String checkOut) {
        long nights = ChronoUnit.DAYS.between(LocalDate.parse(checkIn), LocalDate.parse(checkOut));
        if (nights < 1) {
            return 1;
        }
        return (int) nights;
    }

    private double round2(double value) {
        return Math.round(value * 100) / 100.0;
    }

    private void addSortedByPrice(List<LiveHotel> hotels, LiveHotel hotel) {
        int position = 0;
        while (position < hotels.size() && hotels.get(position).getPricePerNight() <= hotel.getPricePerNight()) {
            position++;
        }
        hotels.add(position, hotel);
    }
}
