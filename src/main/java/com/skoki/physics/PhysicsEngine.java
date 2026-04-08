package com.skoki.physics;

import com.skoki.model.GamePhase;
import com.skoki.model.SkiJump;
import com.skoki.model.SkiJumper;

/**
 * Physics engine for the ski jumping simulation.
 *
 * <p>Implements simplified but realistic physics including:
 * <ul>
 *   <li>Inrun acceleration with gravity and kinetic friction</li>
 *   <li>Aerodynamic lift and drag during flight</li>
 *   <li>Wind effects on trajectory</li>
 *   <li>Landing detection against the hill profile</li>
 * </ul>
 * </p>
 *
 * <p>Uses SI units throughout (meters, seconds, m/s).</p>
 */
public class PhysicsEngine {

    // Physical constants
    private static final double GRAVITY = 9.81;          // m/s²
    private static final double AIR_DENSITY = 1.2;       // kg/m³
    private static final double INRUN_FRICTION = 0.018;  // kinetic friction coefficient (waxed skis on snow)

    private final WindSimulator wind;

    public PhysicsEngine(WindSimulator wind) {
        this.wind = wind;
    }

    // -------------------------------------------------------------------------
    // Public update method
    // -------------------------------------------------------------------------

    /**
     * Advance the physics simulation by {@code dt} seconds.
     *
     * @param jumper  the ski jumper state (modified in-place)
     * @param hill    the current ski jump hill geometry
     * @param dt      time step in seconds
     */
    public void update(SkiJumper jumper, SkiJump hill, double dt) {
        switch (jumper.getPhase()) {
            case GATE:
                // Waiting – no movement
                break;
            case INRUN:
                updateInrun(jumper, hill, dt);
                break;
            case FLIGHT:
                updateFlight(jumper, hill, dt);
                break;
            case LANDING:
                updateLanding(jumper, hill, dt);
                break;
            case FINISHED:
                // Nothing to simulate
                break;
        }
    }

    // -------------------------------------------------------------------------
    // Phase-specific simulation
    // -------------------------------------------------------------------------

    /**
     * Simulate acceleration down the inrun ramp.
     *
     * <p>The skier moves along a straight ramp at {@code inrunAngle} degrees.
     * Acceleration = g*sin(θ) – μ*g*cos(θ), where μ is friction.</p>
     */
    private void updateInrun(SkiJumper jumper, SkiJump hill, double dt) {
        double theta = Math.toRadians(hill.getInrunAngle());
        double accel = GRAVITY * Math.sin(theta) - INRUN_FRICTION * GRAVITY * Math.cos(theta);
        // Add slight head-wind resistance proportional to v²
        double v = jumper.getInrunSpeed();
        double dragAccel = 0.5 * AIR_DENSITY * 0.15 * v * v / SkiJumper.MASS_KG; // CdA_inrun = 0.15
        double newSpeed = v + (accel - dragAccel) * dt;
        jumper.setInrunSpeed(Math.max(0, newSpeed));
    }

    /**
     * Perform the takeoff: convert inrun speed to a 2-D velocity vector
     * using the takeoff angle and jump quality.
     *
     * @param jumper       the ski jumper
     * @param hill         the hill
     * @param jumpQuality  0.0 (no jump) to 1.0 (perfect jump)
     */
    public void performTakeoff(SkiJumper jumper, SkiJump hill, double jumpQuality) {
        jumper.setJumpQuality(jumpQuality);
        double v = jumper.getInrunSpeed();

        // Base takeoff angle from hill + bonus from jump quality (0 – 2.5 degrees extra)
        double baseAngle = hill.getTakeoffAngle();
        double bonusAngle = jumpQuality * 2.5;
        double totalAngle = Math.toRadians(baseAngle + bonusAngle);

        jumper.setVx(v * Math.cos(totalAngle));
        jumper.setVy(v * Math.sin(totalAngle));

        // Set starting position at the takeoff point (0,0)
        jumper.setX(0.0);
        jumper.setY(0.0);
        jumper.setPhase(GamePhase.FLIGHT);
    }

    /**
     * Simulate flight with aerodynamic lift, drag and wind.
     */
    private void updateFlight(SkiJumper jumper, SkiJump hill, double dt) {
        double vx = jumper.getVx();
        double vy = jumper.getVy();

        // Relative velocity accounting for wind
        double relVx = vx - wind.getWindX();
        double relVy = vy;
        double vRel2 = relVx * relVx + relVy * relVy;
        double vRel = Math.sqrt(vRel2);

        // Drag force components (opposing relative motion)
        double dragCoeff = 0.5 * AIR_DENSITY * SkiJumper.DRAG_AREA;
        double fDrag = dragCoeff * vRel2;
        double ax_drag = (vRel > 0) ? -fDrag * relVx / vRel / SkiJumper.MASS_KG : 0;
        double ay_drag = (vRel > 0) ? -fDrag * relVy / vRel / SkiJumper.MASS_KG : 0;

        // Lift force (perpendicular to velocity, upward component)
        double liftCoeff = 0.5 * AIR_DENSITY * SkiJumper.LIFT_AREA;
        double fLift = liftCoeff * vRel2;
        // Lift acts upward and slightly backward (simplified model)
        double flightAngle = Math.atan2(vy, vx);
        double ax_lift =  fLift * Math.sin(flightAngle) / SkiJumper.MASS_KG * 0.3; // small backward component
        double ay_lift =  fLift * Math.cos(flightAngle) / SkiJumper.MASS_KG;

        // Total accelerations
        double ax = ax_drag + ax_lift;
        double ay = -GRAVITY + ay_drag + ay_lift;

        // Integrate velocity
        double newVx = vx + ax * dt;
        double newVy = vy + ay * dt;

        // Integrate position
        double newX = jumper.getX() + vx * dt + 0.5 * ax * dt * dt;
        double newY = jumper.getY() + vy * dt + 0.5 * ay * dt * dt;

        jumper.setVx(newVx);
        jumper.setVy(newVy);
        jumper.setX(newX);
        jumper.setY(newY);

        // Check landing: compare skier Y with hill slope at skier X
        double slopeY = hill.getLandingSlopeY(newX);
        if (newX > 5.0 && newY <= slopeY) {
            triggerLanding(jumper, hill);
        }

        // Safety: if skier has flown past the hill size limit, force landing
        if (newX > hill.getHillSizeHs() * 1.05) {
            jumper.setY(slopeY);
            triggerLanding(jumper, hill);
        }
    }

    /**
     * Transition to the LANDING phase, compute landing distance.
     */
    private void triggerLanding(SkiJumper jumper, SkiJump hill) {
        double distance = computeLandingDistance(jumper.getX(), hill);
        jumper.setLandingDistance(distance);

        // Telemark landing: if flight angle is close to slope angle, it's clean
        double flightAngle = Math.abs(jumper.getFlightAngle());
        double slopeAngle = hill.getLandingAngle();
        boolean telemark = Math.abs(flightAngle + slopeAngle) < 12.0;
        jumper.setTelemarkLanding(telemark);

        jumper.setPhase(GamePhase.LANDING);
    }

    /**
     * Compute the landing distance along the slope from the takeoff point.
     * Uses the horizontal distance {@code x} and the slope angle.
     *
     * @param x    horizontal distance from takeoff (m)
     * @param hill the hill
     * @return distance along slope (m)
     */
    public double computeLandingDistance(double x, SkiJump hill) {
        // Distance along slope = x / cos(landingAngle)
        return x / Math.cos(Math.toRadians(hill.getLandingAngle()));
    }

    /**
     * Simulate the skier decelerating on the landing outrun.
     */
    private void updateLanding(SkiJumper jumper, SkiJump hill, double dt) {
        double v = jumper.getSpeed();
        // Simple friction deceleration
        double decel = GRAVITY * 0.05; // friction on outrun snow
        double newV = Math.max(0, v - decel * dt);
        if (v > 0) {
            double ratio = newV / v;
            jumper.setVx(jumper.getVx() * ratio);
            jumper.setVy(jumper.getVy() * ratio);
        }
        if (newV == 0) {
            jumper.setPhase(GamePhase.FINISHED);
        }
    }
}
