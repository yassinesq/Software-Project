package com.yallahnsafro.model;

/**
 * Anything that can be suggested for a trip and put into an itinerary:
 * a flight, a hotel, a restaurant or an activity. This is the parent class —
 * each child class is one category and adds its own details.
 */
public abstract class TravelOption {
    private String optionId;
    private String name;
    private String location;
    private String providerLink;   // FR8: link to the provider's page for this option
    private PriceInfo price;

    protected TravelOption(String optionId, String name, String location, PriceInfo price) {
        this.optionId = optionId;
        this.name = name;
        this.location = location;
        this.price = price;
    }

    /** Each child answers its own category: FLIGHT, HOTEL, RESTAURANT or ACTIVITY. */
    public abstract ItemCategory getCategory();

    public String getOptionId() { return optionId; }
    public void setOptionId(String optionId) { this.optionId = optionId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getProviderLink() { return providerLink; }
    public void setProviderLink(String providerLink) { this.providerLink = providerLink; }
    public PriceInfo getPrice() { return price; }
    public void setPrice(PriceInfo price) { this.price = price; }
}
