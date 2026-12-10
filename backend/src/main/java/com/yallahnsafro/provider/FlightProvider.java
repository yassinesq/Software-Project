package com.yallahnsafro.provider;

import com.yallahnsafro.model.FlightOption;
import java.util.List;

/**
 * Anything that can search flights (Strategy pattern): Duffel today,
 * the sample provider for demos, another API tomorrow — same two methods.
 */
public interface FlightProvider {
    String name();
    List<FlightOption> searchFlights(SearchCriteria criteria) throws ProviderException;
}
