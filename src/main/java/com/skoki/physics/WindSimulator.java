package com.skoki.physics;

import java.util.Random;

/**
 * Simulates wind conditions that affect the ski jumper during flight.
 *
 * <p>Wind is modelled as a 2-D vector in the jump profile plane.  A positive
 * {@code windX} value means a tailwind (helping the jumper), a negative value
 * means a headwind (slowing the jumper).  The wind speed fluctuates slightly
 * over time to give a realistic feel.</p>
 */
public class WindSimulator {

    /** Maximum wind speed that the simulator will generate (m/s). */
    private static final double MAX_WIND_SPEED = 4.0;

    /** How quickly the wind speed changes (m/s per second). */
    private static final double CHANGE_RATE = 0.3;

    private double baseWindX;   // m/s – base horizontal wind (+ tailwind, – headwind)
    private double windX;       // m/s – current horizontal wind
    private final Random random;

    public WindSimulator() {
        this.random = new Random();
        randomiseBaseWind();
        this.windX = baseWindX;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Advance the wind simulation by {@code dt} seconds.  The current wind
     * value drifts toward the base value with small random perturbations.
     *
     * @param dt time step in seconds
     */
    public void update(double dt) {
        // Gaussian perturbation
        double noise = random.nextGaussian() * CHANGE_RATE * dt;
        windX = windX + noise + (baseWindX - windX) * 0.1 * dt;
        // Clamp
        windX = Math.max(-MAX_WIND_SPEED, Math.min(MAX_WIND_SPEED, windX));
    }

    /**
     * Randomise the base wind for a new jump attempt.
     */
    public void randomiseBaseWind() {
        // Slightly bias toward headwind (more challenging)
        baseWindX = (random.nextDouble() * 2 - 1.3) * MAX_WIND_SPEED * 0.6;
        windX = baseWindX;
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    /** Horizontal wind speed in m/s (+ = tailwind, – = headwind). */
    public double getWindX() { return windX; }

    /**
     * Returns a human-readable description of wind conditions.
     *
     * @return e.g. "Head 2.3 m/s" or "Tail 1.1 m/s"
     */
    public String getWindDescription() {
        if (windX < -0.1) {
            return String.format("Head %.1f m/s", -windX);
        } else if (windX > 0.1) {
            return String.format("Tail %.1f m/s", windX);
        } else {
            return "Calm";
        }
    }

    /**
     * Returns the wind compensation factor applied in scoring
     * (positive = disadvantage compensated, negative = advantage penalised).
     *
     * <p>Per FIS rules approx. 1.8 m per 1 m/s headwind for HS130.</p>
     */
    public double getWindCompensation(double hillSize) {
        // simplified linear model: factor scales with hill size
        double factor = hillSize / 130.0 * 1.8;
        return -windX * factor; // headwind gives positive compensation
    }
}
