package com.yallahnsafro.service;

import com.yallahnsafro.model.BudgetEstimate;
import com.yallahnsafro.model.ItineraryItem;
import com.yallahnsafro.model.ItemCategory;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.TripPlan;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Computes the budget of a plan (FR6): walks every itinerary item, takes its
 * price, converts the currency, multiplies by the right number
 * (per person × travelers, per night × nights, per group × 1)
 * and adds it to its category subtotal.
 */
@Service
public class BudgetCalculator {
    private final CurrencyConverter converter;

    public BudgetCalculator(CurrencyConverter converter) { this.converter = converter; }

    public BudgetEstimate calculateBudget(TripPlan plan) {
        if (plan.getItinerary() == null) throw new IllegalStateException("Generate an itinerary before calculating the budget");
        String currency = plan.getPreferences().getCurrency();
        BudgetEstimate estimate = new BudgetEstimate(UUID.randomUUID().toString(), currency);
        for (ItineraryItem item : plan.getItinerary().allItems()) {
            PriceInfo price = item.effectivePrice();
            if (price == null) continue;
            if (!price.hasValidLabel()) throw new IllegalStateException("Price of '" + item.getTitle() + "' has no valid provenance label");
            BigDecimal amount = converter.convert(price.getAmount(), price.getCurrency(), currency);
            amount = amount.multiply(BigDecimal.valueOf(multiplier(price, plan)));
            estimate.add(item.category(), amount);
        }
        plan.setBudgetEstimate(estimate);
        return estimate;
    }

    private long multiplier(PriceInfo price, TripPlan plan) {
        return switch (price.getUnit()) {
            case PER_PERSON -> plan.getNumberOfTravelers();
            case PER_NIGHT -> Math.max(1, plan.numberOfNights());
            case PER_GROUP -> 1;
        };
    }

    // ----- Diagram API (class diagram, "BudgetCalculator" box) -----
    public Map<ItemCategory, BigDecimal> calculateCategoryTotals(TripPlan plan) {
        return calculateBudget(plan).getCategoryTotals();
    }

    public boolean validateTotal(TripPlan plan) {
        BudgetEstimate e = plan.getBudgetEstimate() != null ? plan.getBudgetEstimate() : calculateBudget(plan);
        return e.validateTotal();
    }

    public boolean validatePriceLabels(TripPlan plan) {
        if (plan.getItinerary() == null) return false;
        for (ItineraryItem item : plan.getItinerary().allItems()) {
            PriceInfo p = item.effectivePrice();
            if (p != null && !p.hasValidLabel()) return false;
        }
        return true;
    }
}
