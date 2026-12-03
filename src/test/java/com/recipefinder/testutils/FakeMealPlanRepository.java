package com.recipefinder.testutils;

import com.recipefinder.entities.MealPlan;
import com.recipefinder.entities.WeekKey;
import com.recipefinder.interfaces.MealPlanConflictException;
import com.recipefinder.interfaces.MealPlanRepository;
import com.recipefinder.interfaces.MealPlanSnapshot;
import com.recipefinder.interfaces.MealPlanStorageException;
import java.util.HashMap;
import java.util.Map;

/** In-memory scheduling storage with controllable failures for use-case tests. */
public final class FakeMealPlanRepository implements MealPlanRepository {

    private final Map<WeekKey, MealPlanSnapshot> plans = new HashMap<>();

    private boolean loadFailure;
    private boolean saveFailure;
    private boolean saveConflict;

    private int loadCalls;
    private int saveCalls;

    public void seed(MealPlanSnapshot snapshot) {
        plans.put(snapshot.plan().getWeekKey(), snapshot);
    }

    /** Inspects stored state without triggering a simulated read failure. */
    public MealPlanSnapshot snapshot(WeekKey key) {
        return plans.getOrDefault(
                key,
                new MealPlanSnapshot(new MealPlan(key), 0));
    }

    public void failLoads() {
        loadFailure = true;
    }

    public void failSaves() {
        saveFailure = true;
    }

    public void conflictOnSave() {
        saveConflict = true;
    }

    public int getLoadCalls() {
        return loadCalls;
    }

    /** Counts save attempts, including attempts that fail. */
    public int getSaveCalls() {
        return saveCalls;
    }

    @Override
    public MealPlanSnapshot load(WeekKey key)
            throws MealPlanStorageException {

        loadCalls++;

        if (loadFailure) {
            throw new MealPlanStorageException("Simulated read failure");
        }

        return snapshot(key);
    }

    @Override
    public MealPlanSnapshot save(MealPlan plan, long expectedRevision)
            throws MealPlanConflictException, MealPlanStorageException {

        saveCalls++;

        if (expectedRevision < 0) {
            throw new IllegalArgumentException("Revision cannot be negative");
        }

        if (saveFailure) {
            throw new MealPlanStorageException("Simulated write failure");
        }

        MealPlanSnapshot current = snapshot(plan.getWeekKey());

        if (saveConflict || current.revision() != expectedRevision) {
            throw new MealPlanConflictException("Simulated revision conflict");
        }

        MealPlanSnapshot saved = new MealPlanSnapshot(
                plan,
                Math.addExact(current.revision(), 1L));

        plans.put(plan.getWeekKey(), saved);

        return saved;
    }
}