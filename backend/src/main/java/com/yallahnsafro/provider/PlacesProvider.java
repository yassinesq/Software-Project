package com.yallahnsafro.provider;

import com.yallahnsafro.model.ActivityOption;
import com.yallahnsafro.model.RestaurantOption;
import java.util.List;

/** Anything that can suggest restaurants and activities for a destination. */
public interface PlacesProvider {
    String name();
    List<RestaurantOption> searchRestaurants(SearchCriteria criteria) throws ProviderException;
    List<ActivityOption> searchActivities(SearchCriteria criteria) throws ProviderException;
}
