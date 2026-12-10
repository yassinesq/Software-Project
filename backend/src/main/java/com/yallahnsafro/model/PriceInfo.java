package com.yallahnsafro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A price AND its label (FR9): how much, in which currency, and where it comes from
 * (provenance). A LIVE price must also say which provider gave it and when it was
 * retrieved — hasValidLabel() checks exactly that.
 */
public class PriceInfo {
    private BigDecimal amount;
    private String currency;
    private PriceProvenance provenance;
    private PricingUnit unit;
    private LocalDateTime retrievedAt;   // needed for LIVE prices
    private String provider;             // needed for LIVE prices, for example "Duffel"
    private BigDecimal minimum;          // optional: low end of a price range (estimates)
    private BigDecimal maximum;          // optional: high end of a price range (estimates)

    public PriceInfo(BigDecimal amount, String currency, PriceProvenance provenance, PricingUnit unit) {
        this.amount = amount;
        this.currency = currency;
        this.provenance = provenance;
        this.unit = unit;
    }

    /** Easy way to build a labeled sample (demo) price. */
    public static PriceInfo sample(double amount, String currency, PricingUnit unit) {
        return new PriceInfo(BigDecimal.valueOf(amount), currency, PriceProvenance.SAMPLE, unit);
    }

    /** Easy way to build a live provider price (with provider name and retrieval time). */
    public static PriceInfo live(double amount, String currency, PricingUnit unit, String provider) {
        PriceInfo p = new PriceInfo(BigDecimal.valueOf(amount), currency, PriceProvenance.LIVE, unit);
        p.provider = provider;
        p.retrievedAt = LocalDateTime.now();
        return p;
    }

    public boolean isLive() { return provenance == PriceProvenance.LIVE; }

    /** FR9 rule: every price needs a label; a LIVE price also needs a time and a provider. */
    public boolean hasValidLabel() {
        if (provenance == null) return false;
        if (isLive()) return retrievedAt != null && provider != null && !provider.isBlank();
        return true;
    }

    /** A live price older than 24 hours is stale (probably no longer true). */
    public boolean isStale() {
        return isLive() && retrievedAt != null && retrievedAt.isBefore(LocalDateTime.now().minusHours(24));
    }

    /** The text shown next to the price, for example "Live · Duffel" or "Sample". */
    public String displayLabel() {
        if (provenance == null) return "Unlabeled";
        return switch (provenance) {
            case LIVE -> "Live" + (provider == null ? "" : " · " + provider);
            case ESTIMATE -> "Estimate";
            case SAMPLE -> "Sample";
            case USER_ENTERED -> "User-entered";
        };
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public PriceProvenance getProvenance() { return provenance; }
    public void setProvenance(PriceProvenance provenance) { this.provenance = provenance; }
    public PricingUnit getUnit() { return unit; }
    public void setUnit(PricingUnit unit) { this.unit = unit; }
    public LocalDateTime getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(LocalDateTime retrievedAt) { this.retrievedAt = retrievedAt; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public BigDecimal getMinimum() { return minimum; }
    public void setMinimum(BigDecimal minimum) { this.minimum = minimum; }
    public BigDecimal getMaximum() { return maximum; }
    public void setMaximum(BigDecimal maximum) { this.maximum = maximum; }
}
