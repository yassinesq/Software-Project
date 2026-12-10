package com.yallahnsafro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * The budget of a trip (FR6): one total + one subtotal per category.
 * Rule: the category subtotals must add up to the total — validateTotal() checks it.
 */
public class BudgetEstimate {
    private String estimateId;
    private String currency;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private LocalDateTime calculatedAt = LocalDateTime.now();
    private final Map<ItemCategory, BigDecimal> categoryTotals = new EnumMap<>(ItemCategory.class);

    public BudgetEstimate(String estimateId, String currency) {
        this.estimateId = estimateId;
        this.currency = currency;
    }

    /** Add an amount to one category (and to the total). */
    public void add(ItemCategory category, BigDecimal amount) {
        if (amount == null) return;
        categoryTotals.put(category, categoryTotals.getOrDefault(category, BigDecimal.ZERO).add(amount));
        totalAmount = totalAmount.add(amount);
    }

    public BigDecimal categoryTotal(ItemCategory category) {
        return categoryTotals.getOrDefault(category, BigDecimal.ZERO);
    }

    /** Diagram API: the calculated grand total. */
    public BigDecimal calculateTotal() { return totalAmount; }

    public boolean isWithinBudget(BigDecimal limit) {
        return limit == null || totalAmount.compareTo(limit) <= 0;
    }

    /** True if total == sum of the category totals (no money lost on the way). */
    public boolean validateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : categoryTotals.values()) sum = sum.add(v);
        return sum.compareTo(totalAmount) == 0;
    }

    public String getEstimateId() { return estimateId; }
    public String getCurrency() { return currency; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCalculatedAt() { return calculatedAt; }
    public Map<ItemCategory, BigDecimal> getCategoryTotals() { return categoryTotals; }
}
