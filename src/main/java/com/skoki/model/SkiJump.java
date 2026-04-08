package com.skoki.model;

/**
 * Defines the geometry and metadata of a ski jump hill.
 *
 * <p>All distance values are in meters. Angles are in degrees.</p>
 */
public class SkiJump {

    private final String name;
    private final String location;
    private final HillSize hillSize;

    // Geometry parameters
    private final double inrunLength;       // length of the inrun ramp (m)
    private final double inrunAngle;        // angle of inrun slope (degrees)
    private final double takeoffAngle;      // angle of the takeoff table (degrees above horizontal)
    private final double landingAngle;      // angle of the landing slope (degrees)
    private final double kPoint;            // K-point distance (m)
    private final double hillSize_hs;       // Hill Size (HS) – maximum permitted distance (m)
    private final double tableLength;       // length of takeoff table (m)

    // Calculated world-space coordinates
    private final double takeoffX;
    private final double takeoffY;
    private final double startY;            // height of inrun start above takeoff

    private SkiJump(Builder builder) {
        this.name = builder.name;
        this.location = builder.location;
        this.hillSize = builder.hillSize;
        this.inrunLength = builder.inrunLength;
        this.inrunAngle = builder.inrunAngle;
        this.takeoffAngle = builder.takeoffAngle;
        this.landingAngle = builder.landingAngle;
        this.kPoint = builder.kPoint;
        this.hillSize_hs = builder.hillSizeHs;
        this.tableLength = builder.tableLength;

        // Compute takeoff position in world space (takeoff = origin)
        this.takeoffX = 0.0;
        this.takeoffY = 0.0;
        double radInrun = Math.toRadians(inrunAngle);
        this.startY = inrunLength * Math.sin(radInrun);
    }

    // -------------------------------------------------------------------------
    // Predefined ski jumps
    // -------------------------------------------------------------------------

    public static SkiJump normalHill60() {
        return new Builder("Bergisel 60", "Innsbruck, Austria", HillSize.NORMAL)
                .inrunLength(68).inrunAngle(28).takeoffAngle(10.5)
                .landingAngle(34).kPoint(55).hillSizeHs(63).tableLength(6)
                .build();
    }

    public static SkiJump normalHill90() {
        return new Builder("Zakopane NH", "Zakopane, Poland", HillSize.NORMAL)
                .inrunLength(78).inrunAngle(31).takeoffAngle(10)
                .landingAngle(35).kPoint(80).hillSizeHs(90).tableLength(7)
                .build();
    }

    public static SkiJump largeHill120() {
        return new Builder("Wielka Krokiew K120", "Zakopane, Poland", HillSize.LARGE)
                .inrunLength(85).inrunAngle(33).takeoffAngle(11)
                .landingAngle(36).kPoint(110).hillSizeHs(120).tableLength(7.5)
                .build();
    }

    public static SkiJump largeHill130() {
        return new Builder("Bergisel K130", "Innsbruck, Austria", HillSize.LARGE)
                .inrunLength(88).inrunAngle(35).takeoffAngle(11)
                .landingAngle(37).kPoint(120).hillSizeHs(130).tableLength(7.5)
                .build();
    }

    public static SkiJump flyingHill185() {
        return new Builder("Vikersundbakken HS185", "Vikersund, Norway", HillSize.FLYING)
                .inrunLength(102).inrunAngle(38).takeoffAngle(11.5)
                .landingAngle(37).kPoint(170).hillSizeHs(185).tableLength(8)
                .build();
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public String getName() { return name; }
    public String getLocation() { return location; }
    public HillSize getHillSize() { return hillSize; }
    public double getInrunLength() { return inrunLength; }
    public double getInrunAngle() { return inrunAngle; }
    public double getTakeoffAngle() { return takeoffAngle; }
    public double getLandingAngle() { return landingAngle; }
    public double getKPoint() { return kPoint; }
    public double getHillSizeHs() { return hillSize_hs; }
    public double getTableLength() { return tableLength; }
    public double getTakeoffX() { return takeoffX; }
    public double getTakeoffY() { return takeoffY; }
    public double getStartY() { return startY; }

    /**
     * Compute the Y (height) position on the landing slope at horizontal
     * distance {@code x} from the takeoff point.
     *
     * @param x horizontal distance from takeoff (m), positive = downhill
     * @return height relative to takeoff point (negative = lower)
     */
    public double getLandingSlopeY(double x) {
        if (x <= 0) return 0;
        return -x * Math.tan(Math.toRadians(landingAngle));
    }

    @Override
    public String toString() {
        return name + " (HS" + (int) hillSize_hs + ") – " + location;
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    public static class Builder {
        private final String name;
        private final String location;
        private final HillSize hillSize;
        private double inrunLength, inrunAngle, takeoffAngle, landingAngle;
        private double kPoint, hillSizeHs, tableLength;

        public Builder(String name, String location, HillSize hillSize) {
            this.name = name;
            this.location = location;
            this.hillSize = hillSize;
        }

        public Builder inrunLength(double v)  { inrunLength = v; return this; }
        public Builder inrunAngle(double v)   { inrunAngle = v; return this; }
        public Builder takeoffAngle(double v) { takeoffAngle = v; return this; }
        public Builder landingAngle(double v) { landingAngle = v; return this; }
        public Builder kPoint(double v)       { kPoint = v; return this; }
        public Builder hillSizeHs(double v)   { hillSizeHs = v; return this; }
        public Builder tableLength(double v)  { tableLength = v; return this; }

        public SkiJump build() { return new SkiJump(this); }
    }

    // -------------------------------------------------------------------------
    // Inner enum
    // -------------------------------------------------------------------------

    public enum HillSize {
        NORMAL("Normal Hill"),
        LARGE("Large Hill"),
        FLYING("Flying Hill");

        private final String label;

        HillSize(String label) { this.label = label; }

        public String getLabel() { return label; }
    }
}
