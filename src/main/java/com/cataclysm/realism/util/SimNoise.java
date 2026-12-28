package com.cataclysm.realism.util;

/**
 * Deterministic fast value/gradient noise for atmospheric wind gusts,
 * seismic fracture fields, meandering tornado tracks, and wildfire plumes.
 */
public final class SimNoise {
    private SimNoise() {}

    private static long hash(long x, long y, long z, long seed) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xBF58476D1CE4E5B9L) ^ (z * 0x94D049BB133111EBL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    private static double lattice(long x, long y, long z, long seed) {
        long h = hash(x, y, z, seed);
        return ((h & 0xFFFFFFL) / (double) 0x800000L) - 1.0;
    }

    public static double valueNoise3D(double x, double y, double z, long seed) {
        long xi = (long) Math.floor(x);
        long yi = (long) Math.floor(y);
        long zi = (long) Math.floor(z);

        double xf = fade(x - xi);
        double yf = fade(y - yi);
        double zf = fade(z - zi);

        double c000 = lattice(xi, yi, zi, seed);
        double c100 = lattice(xi + 1, yi, zi, seed);
        double c010 = lattice(xi, yi + 1, zi, seed);
        double c110 = lattice(xi + 1, yi + 1, zi, seed);
        double c001 = lattice(xi, yi, zi + 1, seed);
        double c101 = lattice(xi + 1, yi, zi + 1, seed);
        double c011 = lattice(xi, yi + 1, zi + 1, seed);
        double c111 = lattice(xi + 1, yi + 1, zi + 1, seed);

        double x00 = lerp(c000, c100, xf);
        double x10 = lerp(c010, c110, xf);
        double x01 = lerp(c001, c101, xf);
        double x11 = lerp(c011, c111, xf);

        double y0 = lerp(x00, x10, yf);
        double y1 = lerp(x01, x11, yf);
        return lerp(y0, y1, zf);
    }

    public static double fbm2D(double x, double z, int octaves, long seed) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double norm = 0.0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * valueNoise3D(x * freq, 0.37 * i, z * freq, seed + i * 1337L);
            norm += amp;
            amp *= 0.5;
            freq *= 2.02;
        }
        return norm > 0.0 ? sum / norm : 0.0;
    }

    public static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static float clampF(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
