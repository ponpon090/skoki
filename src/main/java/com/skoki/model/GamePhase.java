package com.skoki.model;

/**
 * Represents the current phase of a ski jump attempt.
 */
public enum GamePhase {
    /** Player is in the starting gate waiting */
    GATE,
    /** Skier is sliding down the inrun ramp */
    INRUN,
    /** Skier is in the air after takeoff */
    FLIGHT,
    /** Skier has landed and is sliding to a stop */
    LANDING,
    /** Jump attempt is finished, showing results */
    FINISHED
}
