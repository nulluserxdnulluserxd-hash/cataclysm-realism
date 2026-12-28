package com.cataclysm.realism.physics;

import net.minecraft.world.phys.Vec3;

/**
 * Analytical Burgers-Rott & Rankine vortex model with boundary-layer radial inflow,
 * vertical core updraft, cyclostrophic pressure deficit, and optional multi-vortex
 * suction sub-vortices for violent EF3–EF5 tornadoes.
 *
 * Burgers-Rott tangential velocity profile:
 *   v_theta(r) = V_max * (1.3979 / rho) * (1 - exp(-1.2564 * rho^2))   where rho = r / r_c
 * Cyclostrophic pressure deficit:
 *   DeltaP(r) = P_inf - P(r) ~ rho_air * V_max^2 * exp(-1.2564 * rho^2)
 */
public final class VortexPhysicsModel {
    private static final double AIR_DENSITY_KG_M3 = 1.225;
    private static final double BR_ALPHA = 1.2564312086261697; // maximizes v_theta at r = r_c
    private static final double BR_NORM = 1.0 / (1.0 - Math.exp(-BR_ALPHA));

    public final double centerX;
    public final double groundY;
    public final double centerZ;
    public final double funnelHeight;
    public final EnhancedFujitaScale scale;
    public final double lifeFactor; // 0..1 intensity envelope (touchdown -> peak -> rope-out)
    public final long ageTicks;
    public final boolean isWaterspout;

    public VortexPhysicsModel(double centerX, double groundY, double centerZ,
                              double funnelHeight, EnhancedFujitaScale scale,
                              double lifeFactor, long ageTicks, boolean isWaterspout) {
        this.centerX = centerX;
        this.groundY = groundY;
        this.centerZ = centerZ;
        this.funnelHeight = funnelHeight;
        this.scale = scale;
        this.lifeFactor = Math.max(0.0, Math.min(1.0, lifeFactor));
        this.ageTicks = ageTicks;
        this.isWaterspout = isWaterspout;
    }

    /** Sample local 3D wind vector (m/s) induced by the tornado vortex at world coordinate (x, y, z). */
    public Vec3 sampleVelocityMs(double x, double y, double z) {
        double heightAboveGround = y - groundY;
        if (heightAboveGround < -8.0 || heightAboveGround > funnelHeight + 35.0) {
            return Vec3.ZERO;
        }
        double dx = x - centerX;
        double dz = z - centerZ;
        // Slight height-dependent helical tilt
        double tiltX = Math.sin(ageTicks * 0.03 + heightAboveGround * 0.04) * (heightAboveGround * 0.03);
        double tiltZ = Math.cos(ageTicks * 0.025 + heightAboveGround * 0.04) * (heightAboveGround * 0.03);
        dx -= tiltX;
        dz -= tiltZ;

        double r = Math.hypot(dx, dz);
        double rc = Math.max(2.0, scale.coreRadiusBlocks * (0.65 + 0.55 * (heightAboveGround / funnelHeight)));
        if (r > scale.outerInfluenceBlocks * 1.35) {
            return Vec3.ZERO;
        }

        double vMax = scale.peakWindMs() * lifeFactor;
        double vTheta;
        double vRadial;
        double vVertical;

        if (r < 0.001) {
            vTheta = 0.0;
            vRadial = 0.0;
            vVertical = vMax * 0.48;
        } else {
            double rho = r / rc;
            // Burgers-Rott smooth profile (peaks at rho = 1.0)
            vTheta = vMax * BR_NORM * (1.0 - Math.exp(-BR_ALPHA * rho * rho)) / Math.max(rho, 0.05);

            // Boundary-layer radial inflow strongest in lowest 28 blocks; slight outflow aloft
            double inflowHeightFactor = Math.exp(-Math.max(0.0, heightAboveGround) / 28.0);
            double outflowFactor = Math.max(0.0, (heightAboveGround - funnelHeight * 0.65) / 25.0);
            vRadial = -vMax * 0.42 * inflowHeightFactor * Math.min(rho, 1.5) * Math.exp(-0.35 * rho * rho)
                    + vMax * 0.25 * outflowFactor * Math.min(rho, 1.0);

            // Strongest updraft in the eyewall/core collar
            double updraftCore = Math.exp(-0.9 * rho * rho);
            vVertical = vMax * 0.55 * updraftCore * (1.0 - 0.3 * Math.max(0.0, heightAboveGround / funnelHeight));
        }

        double nx = r > 0.001 ? dx / r : 1.0;
        double nz = r > 0.001 ? dz / r : 0.0;
        // Counter-clockwise Northern Hemisphere cyclonic rotation
        double tx = -nz;
        double tz = nx;

        double vx = tx * vTheta + nx * vRadial;
        double vz = tz * vTheta + nz * vRadial;
        double vy = vVertical;

        // Superimpose orbiting suction sub-vortices for EF3–EF5 violent tornadoes
        if (scale.multiVortex && lifeFactor > 0.45 && heightAboveGround < 36.0) {
            int subCount = scale.rating >= 5 ? 4 : 3;
            double orbitR = rc * 0.62;
            double orbitSpeed = 0.09;
            for (int i = 0; i < subCount; i++) {
                double ang = ageTicks * orbitSpeed + (2.0 * Math.PI * i / subCount);
                double sx = centerX + Math.cos(ang) * orbitR;
                double sz = centerZ + Math.sin(ang) * orbitR;
                double sdx = x - sx;
                double sdz = z - sz;
                double sr = Math.hypot(sdx, sdz);
                if (sr < rc * 0.55 && sr > 0.01) {
                    double sRho = sr / (rc * 0.28);
                    double boost = 0.36 * vMax * Math.exp(-sRho * sRho);
                    vx += (-sdz / sr) * boost;
                    vz += (sdx / sr) * boost;
                    vy += boost * 0.45;
                }
            }
        }

        return new Vec3(vx, vy, vz);
    }

    /** Barometric pressure drop (hPa) at distance r from the tornado centerline. */
    public double samplePressureDropHpa(double x, double z) {
        double r = Math.hypot(x - centerX, z - centerZ);
        double rho = r / Math.max(2.0, scale.coreRadiusBlocks);
        double vMax = scale.peakWindMs() * lifeFactor;
        double paDrop = AIR_DENSITY_KG_M3 * vMax * vMax * Math.exp(-BR_ALPHA * rho * rho) * 0.6;
        return Math.min(scale.pressureDropHpa * lifeFactor, paDrop / 100.0);
    }
}
