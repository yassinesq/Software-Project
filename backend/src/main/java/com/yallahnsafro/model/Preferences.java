package com.yallahnsafro.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A user's travel preferences (My Journeys page → "Travel preferences").
 * They prefill the forms on the Plan and Explore pages.
 */
public class Preferences {

    private String home = "casablanca";       // home airport id, for example "casablanca"
    private String currency = "USD";          // USD, EUR, GBP or MAD
    private String style = "standard";        // budget, standard or luxury
    private List<String> interests = new ArrayList<>();   // for example ["culture", "food"]

    public String getHome() { return home; }
    public void setHome(String home) { this.home = home; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    public List<String> getInterests() { return interests; }
    public void setInterests(List<String> interests) { this.interests = interests; }
}
