package com.yallahnsafro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.yallahnsafro.model.LiveFlight;
import com.yallahnsafro.model.LiveHotel;
import com.yallahnsafro.service.DuffelService;
import com.yallahnsafro.service.LiteApiService;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks that we read Duffel's and LiteAPI's answers correctly.
 * The answers are recorded JSON files in src/test/resources, so these tests never use the internet.
 */
class LiveProvidersTest {

    private String readTestFile(String name) throws Exception {
        InputStream in = getClass().getResourceAsStream("/" + name);
        String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        in.close();
        return text;
    }

    @Test
    void duffelOffersAreReadCheapestFirst() throws Exception {
        DuffelService duffel = new DuffelService("duffel_test_abc");
        List<LiveFlight> flights = duffel.readOffers(readTestFile("duffel-offers.json"));

        assertEquals(2, flights.size(), "the broken offer in the file is skipped");

        LiveFlight cheapest = flights.get(0);
        assertEquals("Duffel Airways", cheapest.getAirline());
        assertEquals(410.00, cheapest.getPrice(), 0.001);   // total for all passengers
        assertEquals("EUR", cheapest.getCurrency());
        assertEquals("09:15", cheapest.getDepartTime());
        assertEquals(0, cheapest.getStops());

        LiveFlight connecting = flights.get(1);
        assertEquals(1, connecting.getStops());
        assertEquals("CDG", connecting.getTo());
        assertEquals("12:05", connecting.getArriveTime());
    }

    @Test
    void duffelWithNoOffersIsAnError() {
        DuffelService duffel = new DuffelService("duffel_test_abc");
        assertThrows(Exception.class, () -> duffel.readOffers("{\"data\":{\"offers\":[]}}"));
    }

    @Test
    void duffelWithoutTokenIsNotConfigured() {
        assertFalse(new DuffelService("").isConfigured());
    }

    @Test
    void liteApiKeepsTheCheapestRoomOfEachHotel() throws Exception {
        LiteApiService liteApi = new LiteApiService("sand_key");
        Map<String, LiveHotel> hotelList = liteApi.readHotelList(readTestFile("liteapi-hotels.json"), "Paris");
        List<LiveHotel> hotels = liteApi.readRates(readTestFile("liteapi-rates.json"), hotelList, 3);

        assertEquals(2, hotels.size(), "a hotel without rates and an unknown hotel id are ignored");
        assertEquals("Hotel Lumiere", hotels.get(0).getName());
        assertEquals(100.00, hotels.get(0).getPricePerNight(), 0.001);   // cheapest room: 300 EUR / 3 nights
        assertEquals(300.00, hotels.get(0).getTotal(), 0.001);
        assertEquals(3.0, hotels.get(0).getRating(), 0.001);
        assertEquals("Grand Hotel Test", hotels.get(1).getName());
        assertEquals(300.00, hotels.get(1).getPricePerNight(), 0.001);
    }

    @Test
    void liteApiWithoutKeyIsNotConfigured() {
        assertFalse(new LiteApiService("").isConfigured());
        assertNull(new LiveHotel().getRating());
    }
}
