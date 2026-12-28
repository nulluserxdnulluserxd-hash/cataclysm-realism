package com.cataclysm.realism.physics;

import com.cataclysm.realism.util.SimNoise;

/**
 * Real-world severe-weather atmospheric thermodynamics & kinematics model.
 * Computes CAPE, CIN, Storm-Relative Helicity (SRH), Significant Tornado Parameter (STP),
 * Lifted Condensation Level (LCL), NOAA Wind Chill, and barometric pressure tendency.
 */
public final class MeteorologyEngine {
    public record SoundingMetrics(
            double capeJkg,
            double cinJkg,
            double srh01M2s2,
            double srh03M2s2,
            double stpIndex,
            double lclMeters,
            double feelsLikeC,
            double dewPointC,
            String pressureTrend
    ) {}

    private double lastPressureHpa = 1013.25;
    private double pressureRateHpaPerMin = 0.0;

    public SoundingMetrics compute(double tempC, double humidity01, double pressureHpa,
                                   double windSpeedMs, double windShearMs, boolean stormActive) {
        double rh = SimNoise.clamp(humidity01, 0.05, 1.0);
        // Magnus-Tetens dew point approximation
        double a = 17.27;
        double b = 237.7;
        double alpha = ((a * tempC) / (b + tempC)) + Math.log(rh);
        double dewPointC = (b * alpha) / (a - alpha);

        // Espy Lifted Condensation Level (LCL) cloud-base height in meters
        double lclMeters = Math.max(120.0, 125.0 * Math.max(0.5, tempC - dewPointC));

        // Pressure tendency (hPa/min)
        double delta = pressureHpa - lastPressureHpa;
        pressureRateHpaPerMin = pressureRateHpaPerMin * 0.92 + (delta * 12.0) * 0.08;
        lastPressureHpa = pressureHpa;
        String trend;
        if (pressureRateHpaPerMin <= -1.8) trend = "FALLING RAPIDLY";
        else if (pressureRateHpaPerMin <= -0.5) trend = "FALLING";
        else if (pressureRateHpaPerMin >= 0.8) trend = "RISING";
        else trend = "STEADY";

        // Convective Available Potential Energy (CAPE, J/kg)
        double thermalBuoyancy = Math.max(0.0, (tempC - 10.0) * 95.0) * (0.4 + 0.9 * rh);
        double pressureLift = Math.max(0.0, (1016.0 - pressureHpa) * 32.0);
        double cape = SimNoise.clamp(thermalBuoyancy + pressureLift + (stormActive ? 1100.0 : 0.0), 0.0, 5600.0);

        // Convective Inhibition (CIN, J/kg) — cap breaks as storm approaches
        double cin = stormActive ? Math.max(0.0, 25.0 - pressureLift * 0.05)
                : SimNoise.clamp(120.0 - rh * 80.0, 0.0, 240.0);

        // Storm-Relative Helicity (0-1 km and 0-3 km, m^2/s^2)
        double srh01 = SimNoise.clamp(windShearMs * windSpeedMs * 1.15 + (stormActive ? 160.0 : 0.0), 0.0, 750.0);
        double srh03 = SimNoise.clamp(srh01 * 1.65, 0.0, 1100.0);

        // NOAA-inspired Significant Tornado Parameter (STP)
        double shearTerm = SimNoise.clamp(windShearMs / 20.0, 0.0, 1.5);
        double lclTerm = SimNoise.clamp((2000.0 - lclMeters) / 1000.0, 0.0, 1.0);
        double stp = (cape / 1500.0) * lclTerm * (srh01 / 150.0) * shearTerm;

        // Feels-like temperature: NOAA Wind Chill when cold, Steadman/Rothfusz Heat Index when hot
        double windKmh = windSpeedMs * 3.6;
        double feelsLike;
        if (tempC <= 10.0 && windKmh > 4.8) {
            feelsLike = 13.12 + 0.6215 * tempC
                    - 11.37 * Math.pow(windKmh, 0.16)
                    + 0.3965 * tempC * Math.pow(windKmh, 0.16);
        } else if (tempC >= 27.0) {
            feelsLike = tempC + (rh - 0.4) * 14.0;
        } else {
            feelsLike = tempC;
        }

        return new SoundingMetrics(cape, cin, srh01, srh03, stp, lclMeters, feelsLike, dewPointC, trend);
    }

    /** Parcel updraft speed ceiling from CAPE: w_max = sqrt(2 * CAPE) [m/s]. */
    public static double maxUpdraftMs(double capeJkg) {
        return Math.sqrt(Math.max(0.0, 2.0 * capeJkg));
    }
}
