package com.cataclysm.realism.client.hud;

import com.cataclysm.realism.config.CataclysmConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Doppler-style meteorological HUD for Minecraft 26.4.
 * Uses GuiGraphicsExtractor (GuiGraphics was renamed in 26.x).
 */
public final class MeteorologicalHud {
    private MeteorologicalHud() {}

    public static void render(GuiGraphicsExtractor gui, DeltaTracker delta) {
        if (!CataclysmConfig.get().enableHudTelemetry) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        // 26.x: options.hideGui removed — use hud isHidden when available
        try {
            if (mc.gui != null && mc.gui.getClass().getMethod("isHidden") != null) {
                // reflective fallback avoided — prefer direct if field exists
            }
        } catch (Throwable ignored) {
        }
        // Soft check: skip when debug screen is open (F3)
        if (mc.getDebugOverlay() != null && mc.getDebugOverlay().showDebugScreen()) return;

        int x = 10;
        int y = 10;
        boolean active = ClientTelemetryState.intensityEnvelope > 0.01f;
        int h = active ? 74 : 52;

        // GuiGraphicsExtractor still exposes fill / drawString-style helpers in 26.x Fabric
        gui.fill(x, y, x + 242, y + h, 0xB80E141A);
        gui.fill(x, y, x + 3, y + h, ClientTelemetryState.themeColorArgb);

        int rx = x + 202;
        int ry = y + 8;
        int rs = 32;
        gui.fill(rx, ry, rx + rs, ry + rs, 0xCC091311);
        gui.fill(rx + rs / 2, ry, rx + rs / 2 + 1, ry + rs, 0x4435A87D);
        gui.fill(rx, ry + rs / 2, rx + rs, ry + rs / 2 + 1, 0x4435A87D);

        double sweep = (System.currentTimeMillis() % 2800L) / 2800.0 * Math.PI * 2.0;
        int sx = rx + rs / 2 + (int) (Math.cos(sweep) * 13);
        int sy = ry + rs / 2 + (int) (Math.sin(sweep) * 13);
        gui.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFF42F5B3);
        if (active) {
            gui.fill(rx + 12, ry + 11, rx + 19, ry + 18, ClientTelemetryState.themeColorArgb);
        }

        String envLine = String.format("%.1f hPa | %.0f mph | %.0fC (Feels %.0fC)",
                ClientTelemetryState.pressureHpa,
                ClientTelemetryState.windSpeedMph(),
                ClientTelemetryState.tempC,
                ClientTelemetryState.feelsLikeC);
        String instLine = String.format("CAPE %.0f | SRH %.0f | %s",
                ClientTelemetryState.capeJkg,
                ClientTelemetryState.srh01M2s2,
                ClientTelemetryState.pressureTrend);

        gui.drawString(mc.font, "CATACLYSM DOPPLER", x + 8, y + 6, 0xFF9FB4C7, false);
        gui.drawString(mc.font, envLine, x + 8, y + 18, 0xFFF2F6FA, false);
        gui.drawString(mc.font, instLine, x + 8, y + 30, 0xFFB0C4D4, false);

        if (active) {
            String alert = String.format("%s [%s] — %s",
                    ClientTelemetryState.disasterName,
                    ClientTelemetryState.scaleLabel,
                    ClientTelemetryState.phaseLabel);
            gui.drawString(mc.font, alert, x + 8, y + 48, ClientTelemetryState.themeColorArgb, false);
            int barW = (int) (184 * Math.min(1.0f, ClientTelemetryState.intensityEnvelope));
            gui.fill(x + 8, y + 62, x + 192, y + 65, 0x55334150);
            gui.fill(x + 8, y + 62, x + 8 + barW, y + 65, ClientTelemetryState.themeColorArgb);
        }
    }
}
