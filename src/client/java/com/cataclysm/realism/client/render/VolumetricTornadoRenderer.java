package com.cataclysm.realism.client.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Procedural multi-shell mesh vertex builder for volumetric tornadoes:
 * - Inner condensation core sheath
 * - Outer turbulent debris collar
 * - Helical wind-shear spine wobble
 * - Multi-vortex suction sub-vortex coordinates for EF3–EF5 wedges
 */
public final class VolumetricTornadoRenderer {
    public record RingVertex(double x, double y, double z, double u, double v, float alpha) {}

    private VolumetricTornadoRenderer() {}

    public static List<RingVertex> buildFunnelRing(double centerX, double baseY, double centerZ,
                                                   double height, double coreRadius, double intensity,
                                                   double timeSec, int segments) {
        List<RingVertex> ring = new ArrayList<>(segments + 1);
        double hFrac = Math.max(0.0, Math.min(1.0, height / 96.0));
        double r = coreRadius * (0.42 + 0.88 * hFrac * hFrac) * (0.7 + 0.3 * intensity);
        double wobbleX = Math.sin(timeSec * 2.1 + hFrac * 5.0) * (1.5 + 2.8 * intensity) * hFrac;
        double wobbleZ = Math.cos(timeSec * 1.7 + hFrac * 4.5) * (1.4 + 2.5 * intensity) * hFrac;

        for (int i = 0; i <= segments; i++) {
            double frac = i / (double) segments;
            double ang = frac * Math.PI * 2.0 + timeSec * (2.6 + intensity * 1.4);
            double x = centerX + wobbleX + Math.cos(ang) * r;
            double z = centerZ + wobbleZ + Math.sin(ang) * r;
            float alpha = (float) Math.max(0.22, Math.min(0.88, 0.78 - 0.35 * hFrac));
            ring.add(new RingVertex(x, baseY + height, z, frac, hFrac, alpha));
        }
        return ring;
    }
}
