package com.cataclysm.realism.physics;

/**
 * Real-world seismology propagation model separating:
 * - P-wave (Primary compressional wave, fast vertical jolt)
 * - S-wave (Secondary shear wave, slower devastating horizontal oscillation)
 * - Rayleigh surface wave (rolling ground motion causing soil liquefaction)
 */
public final class SeismicWaveModel {
    public static final double P_WAVE_SPEED_BLOCKS_PER_SEC = 48.0;
    public static final double S_WAVE_SPEED_BLOCKS_PER_SEC = 28.0;
    public static final double RAYLEIGH_SPEED_BLOCKS_PER_SEC = 22.0;

    public record SeismicReading(
            double pWaveAmplitude,
            double sWaveAmplitude,
            double surfaceWaveAmplitude,
            double momentMagnitude,
            int mercalliIntensity,
            String mercalliRoman,
            boolean liquefactionRisk
    ) {}

    private SeismicWaveModel() {}

    public static SeismicReading sample(double distanceBlocks, double elapsedSec, int intensity1To5, double envelope) {
        double mw = 3.8 + intensity1To5 * 1.04; // M_w ~ 4.8 to 9.0
        double pArrival = distanceBlocks / P_WAVE_SPEED_BLOCKS_PER_SEC;
        double sArrival = distanceBlocks / S_WAVE_SPEED_BLOCKS_PER_SEC;
        double rArrival = distanceBlocks / RAYLEIGH_SPEED_BLOCKS_PER_SEC;

        double atten = 1.0 / (1.0 + (distanceBlocks / (22.0 + intensity1To5 * 12.0)));
        double pAmp = elapsedSec >= pArrival ? 0.28 * atten * envelope * Math.exp(-(elapsedSec - pArrival) * 0.14) : 0.0;
        double sAmp = elapsedSec >= sArrival ? 0.95 * atten * envelope * Math.exp(-(elapsedSec - sArrival) * 0.07) : 0.0;
        double rAmp = elapsedSec >= rArrival ? 0.65 * atten * envelope * Math.exp(-(elapsedSec - rArrival) * 0.06) : 0.0;

        int mmi = (int) Math.max(1, Math.min(12, Math.round((mw * 1.35) * atten)));
        String roman = switch (mmi) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            case 11 -> "XI";
            default -> "XII";
        };
        boolean liquefaction = mmi >= 7 && rAmp > 0.22;
        return new SeismicReading(pAmp, sAmp, rAmp, mw, mmi, roman, liquefaction);
    }
}
