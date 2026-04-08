package com.skoki.scoring;

import com.skoki.model.SkiJump;
import com.skoki.physics.WindSimulator;

/**
 * Calculates the score for a ski jump attempt according to simplified FIS rules.
 *
 * <p>Scoring components:
 * <ol>
 *   <li><b>Distance points</b>: 60 points at the K-point, +/– 1.8 pts per metre
 *       (adjusted for hill size).</li>
 *   <li><b>Style points</b>: up to 20 points from five judges; the highest and
 *       lowest are dropped, giving a maximum of 60.</li>
 *   <li><b>Wind compensation</b>: metres added/subtracted for wind effect.</li>
 *   <li><b>Gate compensation</b>: metres added for lower starting gate.</li>
 * </ol>
 * </p>
 */
public class ScoringSystem {

    private static final int JUDGE_COUNT = 5;
    private static final double STYLE_MAX_PER_JUDGE = 20.0;

    // -------------------------------------------------------------------------
    // Distance points
    // -------------------------------------------------------------------------

    /**
     * Calculate distance points.
     *
     * @param distanceM   measured landing distance in metres
     * @param hill        the hill (provides K-point and point-per-metre value)
     * @return distance points (rounded to 0.5)
     */
    public double calculateDistancePoints(double distanceM, SkiJump hill) {
        double kPoint = hill.getKPoint();
        double pointsPerMetre = getPointsPerMetre(hill);
        double raw = 60.0 + pointsPerMetre * (distanceM - kPoint);
        return Math.max(0, snapToHalf(raw));
    }

    /**
     * Returns the FIS-defined points per metre value for the hill.
     * Normal hills use 2.0, large/flying hills use 1.8.
     */
    private double getPointsPerMetre(SkiJump hill) {
        switch (hill.getHillSize()) {
            case NORMAL:  return 2.0;
            case LARGE:   return 1.8;
            case FLYING:  return 1.2;
            default:      return 1.8;
        }
    }

    // -------------------------------------------------------------------------
    // Style points
    // -------------------------------------------------------------------------

    /**
     * Calculate style points based on flight quality and landing quality.
     *
     * @param jumpQuality     0.0 – 1.0 (from takeoff timing)
     * @param telemarkLanding whether the skier landed in telemark position
     * @return total style points (sum of 3 middle judges × up to 20)
     */
    public double calculateStylePoints(double jumpQuality, boolean telemarkLanding) {
        double[] judgeScores = new double[JUDGE_COUNT];
        for (int i = 0; i < JUDGE_COUNT; i++) {
            judgeScores[i] = computeJudgeScore(jumpQuality, telemarkLanding);
        }
        // Remove highest and lowest
        double total = 0;
        double max = judgeScores[0];
        double min = judgeScores[0];
        for (double s : judgeScores) {
            total += s;
            if (s > max) max = s;
            if (s < min) min = s;
        }
        return snapToHalf(total - max - min);
    }

    private double computeJudgeScore(double jumpQuality, boolean telemark) {
        double base = 10.0 + jumpQuality * 8.0; // 10–18 from quality
        if (telemark) base += 1.5;              // telemark bonus
        // Small random variation ±0.5
        double noise = (Math.random() - 0.5);
        return Math.min(STYLE_MAX_PER_JUDGE, Math.max(0, snapToHalf(base + noise)));
    }

    // -------------------------------------------------------------------------
    // Total score
    // -------------------------------------------------------------------------

    /**
     * Calculate the full score breakdown for a jump.
     *
     * @param distanceM       landing distance in metres
     * @param jumpQuality     takeoff quality 0.0–1.0
     * @param telemarkLanding whether landing was a telemark
     * @param hill            the hill
     * @param windComp        wind compensation metres
     * @return populated {@link JumpScore}
     */
    public JumpScore calculateTotal(double distanceM, double jumpQuality,
                                   boolean telemarkLanding, SkiJump hill,
                                   double windComp) {
        double distancePts = calculateDistancePoints(distanceM + windComp, hill);
        double stylePts    = calculateStylePoints(jumpQuality, telemarkLanding);
        double total       = distancePts + stylePts;
        return new JumpScore(distanceM, distancePts, stylePts, windComp, total);
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    /** Round a value to the nearest 0.5. */
    private double snapToHalf(double v) {
        return Math.round(v * 2.0) / 2.0;
    }

    // -------------------------------------------------------------------------
    // Result container
    // -------------------------------------------------------------------------

    public static class JumpScore {
        private final double distance;
        private final double distancePoints;
        private final double stylePoints;
        private final double windCompensation;
        private final double total;

        public JumpScore(double distance, double distancePoints,
                         double stylePoints, double windCompensation, double total) {
            this.distance = distance;
            this.distancePoints = distancePoints;
            this.stylePoints = stylePoints;
            this.windCompensation = windCompensation;
            this.total = total;
        }

        public double getDistance()         { return distance; }
        public double getDistancePoints()   { return distancePoints; }
        public double getStylePoints()      { return stylePoints; }
        public double getWindCompensation() { return windCompensation; }
        public double getTotal()            { return total; }

        @Override
        public String toString() {
            return String.format(
                "Distance: %.1f m  |  Points: %.1f (dist) + %.1f (style) = %.1f",
                distance, distancePoints, stylePoints, total);
        }
    }
}
