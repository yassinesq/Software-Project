package com.yallahnsafro;

import static org.junit.jupiter.api.Assertions.*;

import com.yallahnsafro.model.*;
import com.yallahnsafro.provider.*;
import com.yallahnsafro.repository.InMemoryTripPlanRepository;
import com.yallahnsafro.service.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Tests for the domain layer added to match the team repo's class diagram. */
class DomainLayerTest {

    private TripPlan plan() {
        TravelPreferences prefs = new TravelPreferences(new BigDecimal("1500"), "USD");
        prefs.addInterest("Museum");
        return new TripPlan("p1", "Paris", "Casablanca",
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 4), 2, prefs);
    }

    private SearchEngine engine() throws Exception {
        File tmp = Files.createTempFile("yn-db", ".json").toFile();
        Files.writeString(tmp.toPath(), "{\"note\":\"test\",\"users\":[],\"flights\":[]}");
        JsonDatabase db = new JsonDatabase(tmp.getPath());
        SampleDataProvider sample = new SampleDataProvider(db);
        return new SearchEngine(null, null, sample, sample);
    }

    private SearchCriteria criteria(TripPlan p) {
        return SearchCriteria.fromTrip(p, "CMN", "CDG", "FR", "MA");
    }

    @Test
    void sampleSearchFindsEverythingLabeledSample() throws Exception {
        SearchResult r = engine().search(criteria(plan()));
        assertFalse(r.getFlights().isEmpty());
        assertFalse(r.getHotels().isEmpty());
        assertFalse(r.getRestaurants().isEmpty());
        assertFalse(r.getActivities().isEmpty());
        assertTrue(r.getFlights().stream().allMatch(f -> f.getPrice().getProvenance() == PriceProvenance.SAMPLE));
        assertTrue(r.getFlights().stream().allMatch(f -> f.getPrice().hasValidLabel()));
    }

    @Test
    void plannerBuildsEveryDayAndBudgetAddsUp() throws Exception {
        TripPlan p = plan();
        SearchEngine engine = engine();
        Itinerary itinerary = new ItineraryPlanner().generateItinerary(p, engine.search(criteria(p)));
        assertEquals(4, itinerary.getDays().size());
        assertFalse(itinerary.getDays().get(0).getItems().isEmpty());

        BudgetCalculator calc = new BudgetCalculator(new FixedRateCurrencyConverter());
        BudgetEstimate budget = calc.calculateBudget(p);
        assertTrue(budget.getTotalAmount().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(budget.validateTotal());
        assertTrue(calc.validatePriceLabels(p));
        assertTrue(calc.validateTotal(p));
    }

    @Test
    void travelerInterfaceFlowSavesThePlan() throws Exception {
        InMemoryTripPlanRepository repo = new InMemoryTripPlanRepository();
        TravelerInterface ui = new TravelerInterface(new Traveler("u1", "Frost"), repo, engine(), new ItineraryPlanner());
        TripPlan p = ui.enterTravelPreferences("Paris", "Casablanca",
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 4), 2,
                new TravelPreferences(new BigDecimal("1500"), "USD"));
        assertEquals(4, ui.getItinerary(p.getPlanId()).getDays().size());
        ui.saveTripPlan(p.getPlanId());
        assertTrue(repo.load(p.getPlanId()).isPresent());
    }

    @Test
    void travelApiProviderFacadeOverSample() throws Exception {
        File tmp = Files.createTempFile("yn-db2", ".json").toFile();
        Files.writeString(tmp.toPath(), "{\"note\":\"test\",\"users\":[],\"flights\":[]}");
        SampleDataProvider sample = new SampleDataProvider(new JsonDatabase(tmp.getPath()));
        TravelAPIProvider api = new TravelAPIProvider("Sample", "sample-data", sample, sample, sample);
        assertTrue(api.isAvailable());
        assertFalse(api.searchFlights(criteria(plan())).isEmpty());
        assertFalse(api.fetchPrices(criteria(plan())).isEmpty());
        assertFalse(new ItineraryPlanner(ExternalAIService.notConfigured()).isAiEnabled());
    }

    @Test
    void travelerCrudAndItemMoves() {
        Traveler t = new Traveler("u1", "Frost");
        TripPlan created = t.createTripPlan("Paris", "Casablanca",
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 4), 2,
                new TravelPreferences(new BigDecimal("1500"), "USD"));
        assertTrue(t.reopenTripPlan(created.getPlanId()).isPresent());
        t.deleteTripPlan(created.getPlanId());
        assertTrue(t.getTripPlans().isEmpty());

        ItineraryDay day = new ItineraryDay(1, LocalDate.of(2027, 3, 1));
        ItineraryItem a = new ItineraryItem("a", "A");
        ItineraryItem b = new ItineraryItem("b", "B");
        day.addItem(a);
        day.addItem(b);
        day.moveItem("b", 0);
        assertEquals("b", day.getItems().get(0).getItemId());
        assertTrue(day.removeItem("a"));
        assertEquals(1, day.getItems().size());
    }

    @Test
    void currencyConverterChangesMoney() {
        FixedRateCurrencyConverter c = new FixedRateCurrencyConverter();
        assertEquals(0, new BigDecimal("92.00").compareTo(c.convert(new BigDecimal("100"), "USD", "EUR")));
        assertEquals(0, new BigDecimal("100").compareTo(c.convert(new BigDecimal("100"), "USD", "USD")));
        assertTrue(c.supports("MAD"));
        assertFalse(c.supports("JPY"));
    }
}
