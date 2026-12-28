package com.cataclysm.realism.client.audio;

/**
 * Physical acoustic helpers: inverse-square distance attenuation, Doppler frequency shift
 * for approaching vortices/meteors/debris, and speed-of-sound lightning delay calculation.
 */
public final class DynamicAudioController {
    public static final double SPEED_OF_SOUND_MS = 343.0;

    private DynamicAudioController() {}

    /** Inverse-square gain attenuation clamped to avoid division by zero. */
    public static float attenuateVolume(double distanceBlocks, double referenceDist, float baseVolume) {
        double safe = Math.max(referenceDist, distanceBlocks);
        double gain = (referenceDist * referenceDist) / (safe * safe);
        return (float) Math.max(0.0, Math.min(baseVolume, baseVolume * gain));
    }

    /** Classical Doppler pitch multiplier given radial closing speed (m/s, positive = approaching). */
    public static float dopplerPitch(double closingSpeedMs, float basePitch) {
        double clamped = Math.max(-180.0, Math.min(180.0, closingSpeedMs));
        double factor = SPEED_OF_SOUND_MS / (SPEED_OF_SOUND_MS - clamped);
        return (float) Math.max(0.45, Math.min(1.85, basePitch * factor));
    }

    /** Realistic thunder delay in 20 Hz ticks for lightning strike distance in blocks/meters. */
    public static long thunderDelayTicks(double distanceBlocks) {
        return Math.max(1L, Math.round((distanceBlocks / SPEED_OF_SOUND_MS) * 20.0));
    }
}
