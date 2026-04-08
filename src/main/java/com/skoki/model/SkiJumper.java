package com.skoki.model;

/**
 * Holds the physical state of the ski jumper during a jump attempt.
 *
 * <p>Coordinates use a 2-D profile plane: X is horizontal distance from the
 * takeoff point (positive = forward/downhill), Y is height above the takeoff
 * point (positive = up).</p>
 */
public class SkiJumper {

    // Position (m)
    private double x;
    private double y;

    // Velocity components (m/s)
    private double vx;
    private double vy;

    // Inrun speed along the ramp (m/s)
    private double inrunSpeed;

    // Current phase
    private GamePhase phase;

    // Jump quality 0.0 – 1.0 (1.0 = perfect timing)
    private double jumpQuality;

    // Body lean angle relative to skis (degrees, used for aerodynamics)
    private double bodyAngle;

    // Landing distance from takeoff (m), set when the jumper lands
    private double landingDistance;

    // Whether the landing was a telemark (bonus)
    private boolean telemarkLanding;

    // -------------------------------------------------------------------------
    // Constants
    // -------------------------------------------------------------------------

    public static final double MASS_KG = 65.0;
    public static final double DRAG_AREA = 0.40;   // m²  (Cd * A in flight position)
    public static final double LIFT_AREA = 0.85;   // m²

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public SkiJumper() {
        reset();
    }

    // -------------------------------------------------------------------------
    // Reset / initialise
    // -------------------------------------------------------------------------

    public void reset() {
        x = 0;
        y = 0;
        vx = 0;
        vy = 0;
        inrunSpeed = 0;
        phase = GamePhase.GATE;
        jumpQuality = 0;
        bodyAngle = 0;
        landingDistance = 0;
        telemarkLanding = false;
    }

    // -------------------------------------------------------------------------
    // Getters / setters
    // -------------------------------------------------------------------------

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }

    public double getY() { return y; }
    public void setY(double y) { this.y = y; }

    public double getVx() { return vx; }
    public void setVx(double vx) { this.vx = vx; }

    public double getVy() { return vy; }
    public void setVy(double vy) { this.vy = vy; }

    public double getInrunSpeed() { return inrunSpeed; }
    public void setInrunSpeed(double inrunSpeed) { this.inrunSpeed = inrunSpeed; }

    public GamePhase getPhase() { return phase; }
    public void setPhase(GamePhase phase) { this.phase = phase; }

    public double getJumpQuality() { return jumpQuality; }
    public void setJumpQuality(double jumpQuality) { this.jumpQuality = Math.max(0, Math.min(1, jumpQuality)); }

    public double getBodyAngle() { return bodyAngle; }
    public void setBodyAngle(double bodyAngle) { this.bodyAngle = bodyAngle; }

    public double getLandingDistance() { return landingDistance; }
    public void setLandingDistance(double landingDistance) { this.landingDistance = landingDistance; }

    public boolean isTelemarkLanding() { return telemarkLanding; }
    public void setTelemarkLanding(boolean telemarkLanding) { this.telemarkLanding = telemarkLanding; }

    /** Returns the total speed in m/s. */
    public double getSpeed() {
        return Math.sqrt(vx * vx + vy * vy);
    }

    /** Returns the flight angle in degrees (positive = climbing). */
    public double getFlightAngle() {
        if (vx == 0) return 90;
        return Math.toDegrees(Math.atan2(vy, vx));
    }
}
