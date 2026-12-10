package com.yallahnsafro.service;

import java.math.BigDecimal;

/** Converts money between currencies (FR17). One small interface, one simple implementation. */
public interface CurrencyConverter {
    BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency);
    boolean supports(String currency);
}
