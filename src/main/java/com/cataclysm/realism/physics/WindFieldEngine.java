package com.cataclysm.realism.physics;

import com.cataclysm.realism.util.SimNoise;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 3D macro-cell atmospheric wind, barometric pressure, temperature, and humidity field.
 * Combines prevailing synoptic winds, Perlin gust turbulence, orographic ridge lift,
 * convective thermal updrafts (wildfires/volcanoes), and analytical tornado vortices.
 */
public final class WindFieldEngine {
    public record ThermalSource(double x, double y, double z, double radius, double updraftMs, double deltaTempC) {}

    private Vec3 baseWindMs = new Vec3(3.2, 0.0, 1.4);
    private double ambientTempC = 20.0;
    private double ambientPressureHpa = 1013.25;
    private double ambientHumidity = 0.45;
    private double gustFactor = 1.0;

    private final List<VortexPhysicsModel> activeVortices = new ArrayList<>();
    private final List<ThermalSource> activeThermals = new ArrayList<>();
    private long tickCounter = 0;

    public void tick() {
        tickCounter++;
        // Slowly meandering synoptic wind direction
        double driftX = SimNoise.fbm2D(tickCounter * 0.0025, 11.7, 3, 4049L) * 6.0;
        double driftZ = SimNoise.fbm2D(29.3, tickCounter * 0.0025, 3, 8191L) * 6.0;
        baseWindMs = new Vec3(baseWindMs.x * 0.98 + driftX * 0.02, 0.0, baseWindMs.z * 0.98 + driftZ * 0.02);
    }

    public void setAtmosphere(Vec3 baseWindMs, double pressureHpa, double tempC, double humidity, double gustFactor) {
        this.baseWindMs = baseWindMs;
        this.ambientPressureHpa = pressureHpa;
        this.ambientTempC = tempC;
        this.ambientHumidity = SimNoise.clamp(humidity, 0.0, 1.0);
        this.gustFactor = Math.max(0.1, gustFactor);
    }

    public void clearDynamicSources() {
        activeVortices.clear();
        activeThermals.clear();
    }

    public void registerVortex(VortexPhysicsModel vortex) {
        activeVortices.add(vortex);
    }

    public void registerThermal(ThermalSource thermal) {
        activeThermals.add(thermal);
    }

    public Vec3 sampleWindMs(double x, double y, double z) {
        double t = tickCounter * 0.035;
        // Boundary-layer logarithmic wind shear (wind faster higher aloft)
        double altitudeFactor = SimNoise.clamp(0.65 + 0.012 * Math.max(0.0, y - 62.0), 0.5, 2.2);

        double gustX = SimNoise.valueNoise3D(x * 0.04 + t, y * 0.04, z * 0.04, 17L) * 4.5 * gustFactor;
        double gustY = SimNoise.valueNoise3D(x * 0.04, y * 0.04 + t, z * 0.04, 31L) * 1.2 * gustFactor;
        double gustZ = SimNoise.valueNoise3D(x * 0.04, y * 0.04, z * 0.04 + t, 53L) * 4.5 * gustFactor;

        double vx = baseWindMs.x * altitudeFactor + gustX;
        double vy = baseWindMs.y + gustY;
        double vz = baseWindMs.z * altitudeFactor + gustZ;

        // Superimpose vortex fields
        for (VortexPhysicsModel vortex : activeVortices) {
            Vec3 v = vortex.sampleVelocityMs(x, y, z);
            vx += v.x;
            vy += v.y;
            vz += v.z;
        }

        // Superimpose convective thermal updrafts (fires, lava vents, pyroclastic columns)
        for (ThermalSource th : activeThermals) {
            double dist = Math.sqrt((x - th.x) * (x - th.x) + (z - th.z) * (z - th.z));
            if (dist < th.radius && y >= th.y - 4.0 && y <= th.y + 90.0) {
                double falloff = 1.0 - (dist / th.radius);
                vy += th.updraftMs * falloff * falloff;
                // Convergent surface inflow into buoyant fire plumes
                if (y - th.y < 14.0 && dist > 0.5) {
                    vx -= ((x - th.x) / dist) * (th.updraftMs * 0.35 * falloff);
                    vz -= ((z - th.z) / dist) * (th.updraftMs * 0.35 * falloff);
                }
            }
        }

        return new Vec3(vx, vy, vz);
    }

    public double samplePressureHpa(double x, double z) {
        double p = ambientPressureHpa;
        for (VortexPhysicsModel vortex : activeVortices) {
            p -= vortex.samplePressureDropHpa(x, z);
        }
        return SimNoise.clamp(p, 870.0, 1050.0);
    }

    public double sampleTemperatureC(double x, double y, double z) {
        // Environmental lapse rate: -6.5 C per 1000m (slightly exaggerated for mountain peaks)
        double temp = ambientTempC - Math.max(0.0, (y - 64.0) * 0.08);
        for (ThermalSource th : activeThermals) {
            double dist = Math.hypot(x - th.x, z - th.z);
            if (dist < th.radius * 1.4) {
                double falloff = 1.0 - (dist / (th.radius * 1.4));
                temp += th.deltaTempC * falloff;
            }
        }
        return temp;
    }

    public double getAmbientPressureHpa() { return ambientPressureHpa; }
    public double getAmbientTempC() { return ambientTempC; }
    public double getAmbientHumidity() { return ambientHumidity; }
    public Vec3 getBaseWindMs() { return baseWindMs; }
    public List<VortexPhysicsModel> getActiveVortices() { return activeVortices; }
}
