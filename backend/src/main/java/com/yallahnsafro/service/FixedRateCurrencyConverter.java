package com.yallahnsafro.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Currency conversion with fixed, approximate rates (demo rates from the SRS:
 * USD, EUR, GBP, MAD). Converted prices are labeled ESTIMATE, never LIVE.
 */
@Component
public class FixedRateCurrencyConverter implements CurrencyConverter {
    // How many units of the currency you get for 1 USD.
    private static final Map<String, BigDecimal> PER_USD = Map.of(
            "USD", new BigDecimal("1"),
            "EUR", new BigDecimal("0.92"),
            "GBP", new BigDecimal("0.79"),
            "MAD", new BigDecimal("10.00"));

    @Override
    public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
        if (amount == null || fromCurrency == null || toCurrency == null) return amount;
        if (fromCurrency.equalsIgnoreCase(toCurrency)) return amount;
        if (!supports(fromCurrency) || !supports(toCurrency)) return amount; // unknown currency: leave as is
        BigDecimal inUsd = amount.divide(PER_USD.get(fromCurrency.toUpperCase()), 6, RoundingMode.HALF_UP);
        return inUsd.multiply(PER_USD.get(toCurrency.toUpperCase())).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean supports(String currency) {
        return currency != null && PER_USD.containsKey(currency.toUpperCase());
    }
}
