package com.cataclysm.realism.client.shader;

import com.cataclysm.realism.client.hud.ClientTelemetryState;

/**
 * Smoothly blends atmospheric sky tint, storm darkness, ash density, heat haze,
 * and blizzard frost vignette parameters fed into cataclysm_atmosphere.fsh.
 */
public final class AtmosphericSkyController {
    private static float stormDarkness = 0f;
    private static float ashDensity = 0f;
    private static float frostAmount = 0f;
    private static float heatHaze = 0f;
    private static float tintR = 1.0f;
    private static float tintG = 1.0f;
    private static float tintB = 1.0f;

    private AtmosphericSkyController() {}

    public static void update() {
        float env = ClientTelemetryState.intensityEnvelope;
        String name = ClientTelemetryState.disasterName.toLowerCase();

        float tDark = 0f, tAsh = 0f, tFrost = 0f, tHeat = 0f;
        float r = 1.0f, g = 1.0f, b = 1.0f;

        if (env > 0.01f) {
            if (name.contains("tornado")) {
                tDark = 0.78f * env;
                r = 0.56f; g = 0.76f; b = 0.68f; // Bruised emerald-slate tornado sky
            } else if (name.contains("supercell")) {
                tDark = 0.85f * env;
                r = 0.45f; g = 0.54f; b = 0.64f;
            } else if (name.contains("volcano")) {
                tDark = 0.68f * env;
                tAsh = 0.82f * env;
                tHeat = 0.55f * env;
                r = 0.88f; g = 0.48f; b = 0.34f;
            } else if (name.contains("wildfire")) {
                tAsh = 0.65f * env;
                tHeat = 0.85f * env;
                r = 1.00f; g = 0.58f; b = 0.30f;
            } else if (name.contains("blizzard")) {
                tDark = 0.42f * env;
                tFrost = 0.90f * env;
                r = 0.80f; g = 0.88f; b = 0.98f;
            } else if (name.contains("meteor")) {
                tAsh = 0.55f * env;
                tHeat = 0.45f * env;
                r = 0.95f; g = 0.72f; b = 0.42f;
            }
        }

        float s = 0.06f;
        stormDarkness += (tDark - stormDarkness) * s;
        ashDensity += (tAsh - ashDensity) * s;
        frostAmount += (tFrost - frostAmount) * s;
        heatHaze += (tHeat - heatHaze) * s;
        tintR += (r - tintR) * s;
        tintG += (g - tintG) * s;
        tintB += (b - tintB) * s;
    }

    public static float getStormDarkness() { return stormDarkness; }
    public static float getAshDensity() { return ashDensity; }
    public static float getFrostAmount() { return frostAmount; }
    public static float getHeatHaze() { return heatHaze; }
    public static float[] getSkyTintRgb() { return new float[]{tintR, tintG, tintB}; }
}
