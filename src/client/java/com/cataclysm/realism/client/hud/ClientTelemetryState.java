package com.cataclysm.realism.client.hud;

/**
 * Client-side mirror of live atmospheric telemetry received from the server at 2 Hz.
 */
public final class ClientTelemetryState {
    public static float windX = 0f;
    public static float windY = 0f;
    public static float windZ = 0f;
    public static float pressureHpa = 1013.25f;
    public static float tempC = 20.0f;
    public static float feelsLikeC = 20.0f;
    public static float capeJkg = 420f;
    public static float srh01M2s2 = 45f;
    public static String pressureTrend = "STEADY";
    public static String disasterName = "None";
    public static String phaseLabel = "Calm";
    public static String scaleLabel = "-";
    public static float intensityEnvelope = 0f;
    public static int themeColorArgb = 0xFF7FA692;
    public static float cameraTrauma = 0f;
    public static float horizontalShakeBias = 0.72f;

    private ClientTelemetryState() {}

    public static float windSpeedMs() {
        return (float) Math.sqrt(windX * windX + windY * windY + windZ * windZ);
    }

    public static float windSpeedMph() {
        return windSpeedMs() * 2.23694f;
    }

    public static void addTrauma(float amount, float horizBias) {
        cameraTrauma = Math.min(1.0f, Math.max(cameraTrauma, amount));
        horizontalShakeBias = horizBias;
    }

    public static void decayTrauma() {
        cameraTrauma = Math.max(0.0f, cameraTrauma - 0.018f);
    }
}
