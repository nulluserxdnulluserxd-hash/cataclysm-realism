package com.cataclysm.realism.physics;

/**
 * NOAA Enhanced Fujita (EF0–EF5) wind speed, damage radius, pressure deficit,
 * and multi-vortex parameters calibrated for realistic Minecraft scale.
 * Reference: https://www.weather.gov/oun/efscale
 */
public enum EnhancedFujitaScale {
    EF0(0, "Gale Tornado",       65,  85,  4.0,  22.0,  8.0, false, 0xFF7FA692),
    EF1(1, "Moderate Tornado",   86, 110,  6.5,  34.0, 14.0, false, 0xFFB8C76F),
    EF2(2, "Significant Tornado",111,135, 10.0,  48.0, 24.0, false, 0xFFE3C24B),
    EF3(3, "Severe Tornado",    136, 165, 15.0,  64.0, 38.0, true,  0xFFEA8C38),
    EF4(4, "Devastating Wedge", 166, 200, 22.0,  82.0, 56.0, true,  0xFFD94A2B),
    EF5(5, "Incredible Wedge",  201, 260, 32.0, 108.0, 82.0, true,  0xFF9C1F38);

    public final int rating;
    public final String label;
    public final int minMph;
    public final int maxMph;
    public final double coreRadiusBlocks;
    public final double outerInfluenceBlocks;
    public final double pressureDropHpa;
    public final boolean multiVortex;
    public final int colorArgb;

    EnhancedFujitaScale(int rating, String label, int minMph, int maxMph,
                              double coreRadiusBlocks, double outerInfluenceBlocks,
                              double pressureDropHpa, boolean multiVortex, int colorArgb) {
        this.rating = rating;
        this.label = label;
        this.minMph = minMph;
        this.maxMph = maxMph;
        this.coreRadiusBlocks = coreRadiusBlocks;
        this.outerInfluenceBlocks = outerInfluenceBlocks;
        this.pressureDropHpa = pressureDropHpa;
        this.multiVortex = multiVortex;
        this.colorArgb = colorArgb;
    }

    /** Peak tangential velocity in meters per second (converted from midpoint MPH). */
    public double peakWindMs() {
        double mph = 0.5 * (minMph + maxMph);
        return mph * 0.44704;
    }

    /** Peak tangential velocity scaled for 20 Hz Minecraft tick physics. */
    public double peakWindBlocksPerTick() {
        // 1 block ≈ 1m; clamp slightly so gameplay stays thrilling & survivable
        return peakWindMs() / 20.0;
    }

    public static EnhancedFujitaScale fromIntensity(int intensity1To5) {
        int clamped = Math.max(0, Math.min(5, intensity1To5));
        return values()[clamped];
    }
}
