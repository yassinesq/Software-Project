package com.yallahnsafro.provider;

import com.yallahnsafro.model.HotelOption;
import java.util.List;

/** Anything that can search hotels (Strategy pattern): LiteAPI today, sample data for demos. */
public interface HotelProvider {
    String name();
    List<HotelOption> searchHotels(SearchCriteria criteria) throws ProviderException;
}
