package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.network.NetworkPayloads;
import com.cataclysm.realism.physics.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Central orchestrator for all multi-domain physics engines, severe-weather thermodynamics,
 * and active natural disasters. Runs cleanly at 20 Hz with budgeted per-tick caps.
 */
public final class DisasterDirector {
    private record DelayedThunder(Vec3 pos, long triggerTick, int intensity) {}

    private final WindFieldEngine windEngine = new WindFieldEngine();
    private final MeteorologyEngine meteorologyEngine = new MeteorologyEngine();
    private final StructuralIntegrityEngine structuralEngine = new StructuralIntegrityEngine();
    private final VolumetricWaterEngine waterEngine = new VolumetricWaterEngine();
    private final ThermalFireEngine fireEngine = new ThermalFireEngine();
    private final GranularPhysicsEngine granularEngine = new GranularPhysicsEngine();

    private final List<DisasterInstance> activeDisasters = new ArrayList<>();
    private final List<DelayedThunder> thunderQueue = new ArrayList<>();

    private MinecraftServer currentServer;
    private long serverTicks = 0;
    private long nextAutoCycleTick = 240 * 20L;

    public void tick(MinecraftServer server) {
        this.currentServer = server;
        serverTicks++;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return;

        windEngine.clearDynamicSources();
        windEngine.tick();

        Iterator<DisasterInstance> it = activeDisasters.iterator();
        boolean heavyRain = false;
        double targetPressure = 1013.25;
        double targetTempC = 20.0;
        double targetHumidity = 0.45;
        double targetGust = 1.0;

        while (it.hasNext()) {
            DisasterInstance d = it.next();
            d.tick(overworld, this);
            double env = d.getEnvelope();
            switch (d.getType()) {
                case TORNADO -> {
                    targetPressure = Math.min(targetPressure, 1013.25 - 48.0 * env);
                    targetHumidity = Math.max(targetHumidity, 0.88);
                    targetGust = Math.max(targetGust, 1.0 + 3.2 * env);
                }
                case SUPERCELL -> {
                    heavyRain = true;
                    targetPressure = Math.min(targetPressure, 992.0);
                    targetHumidity = 0.96;
                    targetGust = Math.max(targetGust, 2.4);
                }
                case BLIZZARD -> {
                    targetTempC = Math.min(targetTempC, -18.0 - 3.0 * d.getIntensity() * env);
                    targetGust = Math.max(targetGust, 2.8);
                }
                case WILDFIRE -> {
                    targetTempC = Math.max(targetTempC, 38.0 + 4.0 * d.getIntensity() * env);
                    targetHumidity = Math.min(targetHumidity, 0.14);
                    targetGust = Math.max(targetGust, 1.9);
                }
                case VOLCANO -> {
                    targetTempC = Math.max(targetTempC, 32.0 + 5.0 * d.getIntensity() * env);
                    targetPressure = Math.min(targetPressure, 998.0);
                }
                default -> {}
            }
            if (d.isFinished()) {
                it.remove();
            }
        }

        windEngine.setAtmosphere(windEngine.getBaseWindMs(), targetPressure, targetTempC, targetHumidity, targetGust);

        // Fixed-tick budgeted physics engines
        structuralEngine.tick(overworld, windEngine);
        waterEngine.tick(overworld);
        fireEngine.tick(overworld, windEngine, heavyRain);
        granularEngine.tick(overworld);

        // Speed-of-sound delayed thunder (~343 m/s)
        Iterator<DelayedThunder> tit = thunderQueue.iterator();
        while (tit.hasNext()) {
            DelayedThunder dt = tit.next();
            if (serverTicks >= dt.triggerTick()) {
                overworld.playSound(null, dt.pos().x, dt.pos().y, dt.pos().z,
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                        Math.min(8.0f, 3.5f + dt.intensity()), 0.72f + overworld.getRandom().nextFloat() * 0.25f);
                tit.remove();
            }
        }

        // Autonomous disaster cycle
        CataclysmConfig cfg = CataclysmConfig.get();
        if (cfg.autoCycleDisasters && activeDisasters.isEmpty() && serverTicks >= nextAutoCycleTick) {
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            if (!players.isEmpty()) {
                ServerPlayer target = players.get(overworld.getRandom().nextInt(players.size()));
                DisasterType randomType = DisasterType.values()[overworld.getRandom().nextInt(DisasterType.values().length)];
                int intensity = cfg.minIntensity + overworld.getRandom().nextInt(Math.max(1, cfg.maxIntensity - cfg.minIntensity + 1));
                Vec3 offset = new Vec3((overworld.getRandom().nextDouble() - 0.5) * 90.0, 0, (overworld.getRandom().nextDouble() - 0.5) * 90.0);
                startDisaster(overworld, randomType, intensity, target.position().add(offset));
            }
            nextAutoCycleTick = serverTicks + Math.max(60, cfg.autoCycleIntervalSeconds) * 20L;
        }

        if (serverTicks % 10 == 0) {
            syncTelemetry(server);
        }
    }

    public DisasterInstance startDisaster(ServerLevel level, DisasterType type, int intensity, Vec3 epicenter) {
        DisasterInstance instance = switch (type) {
            case TORNADO -> new TornadoDisaster(intensity, epicenter);
            case EARTHQUAKE -> new EarthquakeDisaster(intensity, epicenter);
            case VOLCANO -> new VolcanoDisaster(intensity, epicenter);
            case TSUNAMI -> new TsunamiDisaster(intensity, epicenter);
            case SUPERCELL -> new SupercellDisaster(intensity, epicenter);
            case WILDFIRE -> new WildfireDisaster(intensity, epicenter);
            case BLIZZARD -> new BlizzardDisaster(intensity, epicenter);
            case METEOR -> new MeteorDisaster(intensity, epicenter);
            case SINKHOLE -> new SinkholeDisaster(intensity, epicenter);
        };
        activeDisasters.add(instance);

        if (CataclysmConfig.get().enableEasAlerts) {
            String msg = String.format("[EAS ALERT] %s (%s) detected near (%.0f, %.0f)!",
                    type.displayName, instance.getScaleLabel(), epicenter.x, epicenter.z);
            Component alert = Component.literal(msg).withColor(type.themeColorArgb);
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(alert);
            }
        }
        return instance;
    }

    public int stopAll() {
        int count = activeDisasters.size();
        activeDisasters.clear();
        thunderQueue.clear();
        return count;
    }

    public void queueDelayedThunder(Vec3 strikePos, int intensity) {
        long delayTicks = 24L + (long) (Math.random() * 55.0);
        thunderQueue.add(new DelayedThunder(strikePos, serverTicks + delayTicks, intensity));
    }

    /** Real distance-attenuated directional camera trauma shake broadcast over S2C payload. */
    public void broadcastCameraShake(Vec3 origin, double maxRadius, float maxTrauma) {
        if (currentServer == null || maxTrauma <= 0.005f) return;
        for (ServerPlayer player : currentServer.getPlayerList().getPlayers()) {
            double dist = player.position().distanceTo(origin);
            if (dist >= maxRadius) continue;
            float falloff = (float) Math.pow(1.0 - (dist / maxRadius), 1.4);
            float trauma = Math.min(1.0f, maxTrauma * falloff);
            if (trauma > 0.01f) {
                ServerPlayNetworking.send(player, new NetworkPayloads.CameraShakePayload(trauma, 0.72f));
            }
        }
    }

    private void syncTelemetry(MinecraftServer server) {
        DisasterInstance primary = activeDisasters.isEmpty() ? null : activeDisasters.get(0);
        boolean stormActive = primary != null && (primary.getType() == DisasterType.TORNADO || primary.getType() == DisasterType.SUPERCELL);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Vec3 p = player.position();
            Vec3 wind = windEngine.sampleWindMs(p.x, p.y, p.z);
            double pressure = windEngine.samplePressureHpa(p.x, p.z);
            double temp = windEngine.sampleTemperatureC(p.x, p.y, p.z);
            double windSpeed = wind.length();
            double shear = Math.max(2.0, windSpeed * 0.65);

            MeteorologyEngine.SoundingMetrics m = meteorologyEngine.compute(
                    temp, windEngine.getAmbientHumidity(), pressure, windSpeed, shear, stormActive
            );

            String activeName = primary == null ? "None" : primary.getType().displayName;
            String activePhase = primary == null ? DisasterPhase.CALM.label : primary.getPhase().label;
            String activeScale = primary == null ? "-" : primary.getScaleLabel();
            float intensityNorm = primary == null ? 0f : (float) primary.getEnvelope();
            int color = primary == null ? 0xFF7FA692 : primary.getType().themeColorArgb;

            ServerPlayNetworking.send(player, new NetworkPayloads.TelemetryPayload(
                    (float) wind.x, (float) wind.y, (float) wind.z,
                    (float) pressure, (float) temp, (float) m.feelsLikeC(),
                    (float) m.capeJkg(), (float) m.srh01M2s2(), m.pressureTrend(),
                    activeName, activePhase, activeScale,
                    intensityNorm, color
            ));
        }
    }

    public WindFieldEngine getWindEngine() { return windEngine; }
    public MeteorologyEngine getMeteorologyEngine() { return meteorologyEngine; }
    public StructuralIntegrityEngine getStructuralEngine() { return structuralEngine; }
    public VolumetricWaterEngine getWaterEngine() { return waterEngine; }
    public ThermalFireEngine getFireEngine() { return fireEngine; }
    public GranularPhysicsEngine getGranularEngine() { return granularEngine; }
    public List<DisasterInstance> getActiveDisasters() { return Collections.unmodifiableList(activeDisasters); }
}
