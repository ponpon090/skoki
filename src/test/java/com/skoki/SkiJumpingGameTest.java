package com.skoki;

import com.skoki.model.GamePhase;
import com.skoki.model.SkiJump;
import com.skoki.model.SkiJumper;
import com.skoki.physics.PhysicsEngine;
import com.skoki.physics.WindSimulator;
import com.skoki.scoring.ScoringSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for game logic components that do not require a running LibGDX
 * context (physics, scoring, wind simulation, hill geometry).
 */
public class SkiJumpingGameTest {

    // =========================================================================
    // SkiJump model tests
    // =========================================================================

    @Test
    void hillGeometry_kPointAndHsArePositive() {
        SkiJump hill = SkiJump.largeHill130();
        assertTrue(hill.getKPoint() > 0, "K-point must be positive");
        assertTrue(hill.getHillSizeHs() > hill.getKPoint(), "HS must exceed K-point");
    }

    @Test
    void hillGeometry_landingSlopeYNegativeForPositiveX() {
        SkiJump hill = SkiJump.largeHill130();
        double slopeY = hill.getLandingSlopeY(50.0);
        assertTrue(slopeY < 0, "Landing slope should be below takeoff for x > 0");
    }

    @Test
    void hillGeometry_startYHigherThanTakeoff() {
        SkiJump hill = SkiJump.normalHill90();
        assertTrue(hill.getStartY() > 0, "Inrun start must be above takeoff point");
    }

    @Test
    void allPredefinedHillsHaveCorrectHillSize() {
        assertAll(
            () -> assertEquals(SkiJump.HillSize.NORMAL, SkiJump.normalHill60().getHillSize()),
            () -> assertEquals(SkiJump.HillSize.NORMAL, SkiJump.normalHill90().getHillSize()),
            () -> assertEquals(SkiJump.HillSize.LARGE,  SkiJump.largeHill120().getHillSize()),
            () -> assertEquals(SkiJump.HillSize.LARGE,  SkiJump.largeHill130().getHillSize()),
            () -> assertEquals(SkiJump.HillSize.FLYING, SkiJump.flyingHill185().getHillSize())
        );
    }

    // =========================================================================
    // PhysicsEngine tests
    // =========================================================================

    @Test
    void inrunPhysics_speedIncreasesOverTime() {
        WindSimulator wind = new WindSimulator();
        PhysicsEngine engine = new PhysicsEngine(wind);
        SkiJumper jumper = new SkiJumper();
        SkiJump hill = SkiJump.largeHill130();

        jumper.setPhase(GamePhase.INRUN);
        double initialSpeed = jumper.getInrunSpeed();

        // Simulate 2 seconds on the inrun
        for (int i = 0; i < 200; i++) {
            engine.update(jumper, hill, 0.01);
        }

        assertTrue(jumper.getInrunSpeed() > initialSpeed,
                "Speed should increase during inrun acceleration");
    }

    @Test
    void takeoff_switchesPhaseToFlight() {
        WindSimulator wind = new WindSimulator();
        PhysicsEngine engine = new PhysicsEngine(wind);
        SkiJumper jumper = new SkiJumper();
        SkiJump hill = SkiJump.largeHill130();

        jumper.setPhase(GamePhase.INRUN);
        jumper.setInrunSpeed(27.0); // realistic pre-jump speed

        engine.performTakeoff(jumper, hill, 0.8);

        assertEquals(GamePhase.FLIGHT, jumper.getPhase());
        assertTrue(jumper.getVx() > 0, "Horizontal velocity should be positive after takeoff");
        assertTrue(jumper.getVy() > 0, "Vertical velocity should be positive after takeoff");
    }

    @Test
    void takeoff_higherQualityGivesMoreVerticalVelocity() {
        WindSimulator wind = new WindSimulator();
        PhysicsEngine engine = new PhysicsEngine(wind);
        SkiJump hill = SkiJump.largeHill130();

        SkiJumper poor = new SkiJumper();
        poor.setPhase(GamePhase.INRUN);
        poor.setInrunSpeed(25.0);
        engine.performTakeoff(poor, hill, 0.0);

        SkiJumper good = new SkiJumper();
        good.setPhase(GamePhase.INRUN);
        good.setInrunSpeed(25.0);
        engine.performTakeoff(good, hill, 1.0);

        assertTrue(good.getVy() > poor.getVy(),
                "Better jump quality should yield greater initial vertical velocity");
    }

    @Test
    void flight_yDecreasesDueToGravity() {
        WindSimulator wind = new WindSimulator();
        PhysicsEngine engine = new PhysicsEngine(wind);
        SkiJumper jumper = new SkiJumper();
        SkiJump hill = SkiJump.largeHill130();

        // Give jumper a horizontal trajectory
        jumper.setPhase(GamePhase.FLIGHT);
        jumper.setVx(25.0);
        jumper.setVy(0.0);
        jumper.setX(0.0);
        jumper.setY(10.0); // start above slope

        double initialY = jumper.getY();
        for (int i = 0; i < 100; i++) {
            engine.update(jumper, hill, 0.01);
            if (jumper.getPhase() != GamePhase.FLIGHT) break;
        }

        assertTrue(jumper.getY() < initialY || jumper.getPhase() == GamePhase.LANDING,
                "Jumper should fall due to gravity");
    }

    @Test
    void landing_distanceIsComputedAndPhaseChanges() {
        WindSimulator wind = new WindSimulator();
        PhysicsEngine engine = new PhysicsEngine(wind);
        SkiJumper jumper = new SkiJumper();
        SkiJump hill = SkiJump.largeHill130();

        jumper.setPhase(GamePhase.INRUN);
        jumper.setInrunSpeed(28.0);
        engine.performTakeoff(jumper, hill, 0.85);

        // Simulate flight until landing
        int maxSteps = 10000;
        while (jumper.getPhase() == GamePhase.FLIGHT && maxSteps-- > 0) {
            engine.update(jumper, hill, 0.01);
        }

        assertNotEquals(GamePhase.FLIGHT, jumper.getPhase(),
                "Jump should eventually land");
        assertTrue(jumper.getLandingDistance() > 0,
                "Landing distance must be recorded");
    }

    // =========================================================================
    // ScoringSystem tests
    // =========================================================================

    @Test
    void scoring_kPointGives60DistancePoints() {
        ScoringSystem scoring = new ScoringSystem();
        SkiJump hill = SkiJump.largeHill130();
        double pts = scoring.calculateDistancePoints(hill.getKPoint(), hill);
        assertEquals(60.0, pts, 0.01, "K-point should give exactly 60 distance points");
    }

    @Test
    void scoring_beyondKPointGivesMoreThan60Points() {
        ScoringSystem scoring = new ScoringSystem();
        SkiJump hill = SkiJump.largeHill130();
        double pts = scoring.calculateDistancePoints(hill.getKPoint() + 10, hill);
        assertTrue(pts > 60.0, "Landing beyond K-point should give more than 60 points");
    }

    @Test
    void scoring_shortLandingGivesLessThan60Points() {
        ScoringSystem scoring = new ScoringSystem();
        SkiJump hill = SkiJump.largeHill130();
        double pts = scoring.calculateDistancePoints(hill.getKPoint() - 15, hill);
        assertTrue(pts < 60.0, "Short landing should give fewer than 60 distance points");
    }

    @Test
    void scoring_stylePointsNeverExceed60() {
        ScoringSystem scoring = new ScoringSystem();
        // Run many times to check upper bound
        for (int i = 0; i < 100; i++) {
            double style = scoring.calculateStylePoints(1.0, true);
            assertTrue(style <= 60.0, "Style points cannot exceed 60");
            assertTrue(style >= 0.0, "Style points cannot be negative");
        }
    }

    @Test
    void scoring_telemarkGivesHigherStyleThanNoTelemark() {
        // Run enough trials for the average to be meaningful
        ScoringSystem scoring = new ScoringSystem();
        double withTelemark = 0, withoutTelemark = 0;
        int trials = 200;
        for (int i = 0; i < trials; i++) {
            withTelemark    += scoring.calculateStylePoints(0.9, true);
            withoutTelemark += scoring.calculateStylePoints(0.9, false);
        }
        assertTrue(withTelemark > withoutTelemark,
                "Telemark landing should produce higher average style points");
    }

    // =========================================================================
    // WindSimulator tests
    // =========================================================================

    @Test
    void wind_speedWithinBounds() {
        WindSimulator wind = new WindSimulator();
        for (int i = 0; i < 1000; i++) {
            wind.update(0.016);
            assertTrue(Math.abs(wind.getWindX()) <= 4.5,
                    "Wind speed should remain within reasonable bounds");
        }
    }

    @Test
    void wind_descriptionNotEmpty() {
        WindSimulator wind = new WindSimulator();
        String desc = wind.getWindDescription();
        assertNotNull(desc);
        assertFalse(desc.isEmpty());
    }

    @Test
    void wind_compensationSignConvention() {
        WindSimulator wind = new WindSimulator();
        // Force a headwind by setting field via multiple randomisations
        // (statistical: at least one should produce headwind)
        boolean foundHeadwind = false;
        for (int i = 0; i < 50; i++) {
            wind.randomiseBaseWind();
            if (wind.getWindX() < -0.1) {
                double comp = wind.getWindCompensation(130);
                assertTrue(comp > 0,
                        "Headwind compensation should be positive (adds to score)");
                foundHeadwind = true;
                break;
            }
        }
        assertTrue(foundHeadwind, "Should encounter headwind in 50 randomisations");
    }

    // =========================================================================
    // SkiJumper model tests
    // =========================================================================

    @Test
    void jumper_resetClearsState() {
        SkiJumper jumper = new SkiJumper();
        jumper.setVx(20);
        jumper.setVy(5);
        jumper.setX(100);
        jumper.setPhase(GamePhase.FLIGHT);
        jumper.reset();

        assertEquals(0, jumper.getX(), 0.001);
        assertEquals(0, jumper.getVx(), 0.001);
        assertEquals(GamePhase.GATE, jumper.getPhase());
    }

    @Test
    void jumper_speedIsEuclideanNorm() {
        SkiJumper jumper = new SkiJumper();
        jumper.setVx(3);
        jumper.setVy(4);
        assertEquals(5.0, jumper.getSpeed(), 0.001, "Speed should be sqrt(3²+4²)=5");
    }

    @Test
    void jumper_jumpQualityClampedTo01() {
        SkiJumper jumper = new SkiJumper();
        jumper.setJumpQuality(-0.5);
        assertEquals(0.0, jumper.getJumpQuality(), 0.001);
        jumper.setJumpQuality(1.5);
        assertEquals(1.0, jumper.getJumpQuality(), 0.001);
    }

    // =========================================================================
    // GameConfig tests
    // =========================================================================

    @Test
    void gameConfig_defaultsAreLoaded() {
        com.skoki.config.GameConfig cfg = com.skoki.config.GameConfig.getInstance();
        assertEquals(1280, cfg.getWindowWidth());
        assertEquals(720,  cfg.getWindowHeight());
        assertTrue(cfg.getTargetFps() > 0);
        assertTrue(cfg.getPhysicsTimestep() > 0);
    }
}
