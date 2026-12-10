package com.yallahnsafro.provider;

import com.yallahnsafro.model.HotelOption;
import com.yallahnsafro.model.LiveHotel;
import com.yallahnsafro.model.PriceInfo;
import com.yallahnsafro.model.PricingUnit;
import com.yallahnsafro.service.LiteApiService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Adapter: turns the LiteAPI service of this app into a HotelProvider.
 * LiteApiService does the HTTP work and returns LiveHotel objects;
 * this class translates them into the domain model (HotelOption with a labeled price).
 */
@Component
public class LiteApiHotelProvider implements HotelProvider {
    private final LiteApiService liteApi;

    public LiteApiHotelProvider(LiteApiService liteApi) { this.liteApi = liteApi; }

    @Override public String name() { return "LiteAPI"; }

    public boolean isConfigured() { return liteApi.isConfigured(); }

    @Override
    public List<HotelOption> searchHotels(SearchCriteria c) throws ProviderException {
        if (!liteApi.isConfigured()) throw new ProviderException("LiteAPI not configured (no LITEAPI_API_KEY).");
        try {
            List<LiveHotel> live = liteApi.searchHotels(c.getDestinationCity(), c.getDestinationCountry(),
                    String.valueOf(c.getStartDate()), String.valueOf(c.getEndDate()),
                    Math.max(1, c.getTravelers()), c.getCurrency());
            List<HotelOption> result = new ArrayList<>();
            int n = 1;
            for (LiveHotel h : live) {
                PriceInfo price = PriceInfo.live(h.getPricePerNight(), h.getCurrency(), PricingUnit.PER_NIGHT, "LiteAPI");
                Float stars = h.getRating() == null ? null : h.getRating().floatValue();
                result.add(new HotelOption("liteapi-" + (n++), h.getName(),
                        h.getArea() == null || h.getArea().isBlank() ? c.getDestinationCity() : h.getArea(),
                        price, c.getStartDate(), c.getEndDate(), stars));
            }
            return result;
        } catch (ProviderException e) {
            throw e;
        } catch (Exception e) {
            throw new ProviderException("LiteAPI search failed: " + e.getMessage(), e);
        }
    }
}
