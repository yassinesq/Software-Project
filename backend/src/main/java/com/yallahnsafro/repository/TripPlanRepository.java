package com.yallahnsafro.repository;

import com.yallahnsafro.model.TripPlan;
import java.util.List;
import java.util.Optional;

/** Where trip plans are stored (FR7). Today: in memory. Tomorrow: a database — same interface. */
public interface TripPlanRepository {
    void save(TripPlan plan);
    Optional<TripPlan> load(String planId);
    List<TripPlan> findAll();
    boolean delete(String planId);
}
