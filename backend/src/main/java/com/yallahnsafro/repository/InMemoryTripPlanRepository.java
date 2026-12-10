package com.yallahnsafro.repository;

import com.yallahnsafro.model.TripPlan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** The simple TripPlanRepository: plans in a HashMap. They are lost when the app restarts. */
@Repository
public class InMemoryTripPlanRepository implements TripPlanRepository {
    private final Map<String, TripPlan> plans = new HashMap<>();

    @Override public void save(TripPlan plan) { plans.put(plan.getPlanId(), plan); }
    @Override public Optional<TripPlan> load(String planId) { return Optional.ofNullable(plans.get(planId)); }
    @Override public List<TripPlan> findAll() { return new ArrayList<>(plans.values()); }
    @Override public boolean delete(String planId) { return plans.remove(planId) != null; }
}
