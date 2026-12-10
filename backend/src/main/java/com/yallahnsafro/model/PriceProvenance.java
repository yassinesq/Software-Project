package com.yallahnsafro.model;

/**
 * Where a price comes from — the label the user sees (FR9).
 * LIVE = real provider price, ESTIMATE = calculated/converted, SAMPLE = demo data,
 * USER_ENTERED = the traveler typed it himself.
 */
public enum PriceProvenance {
    LIVE, ESTIMATE, SAMPLE, USER_ENTERED
}
