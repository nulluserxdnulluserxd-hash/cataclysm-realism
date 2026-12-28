package com.cataclysm.realism.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persisted configuration for Cataclysm Realism.
 * Supports Low / Medium / High / Ultra performance tiers and fine-grained disaster tuning.
 */
public final class CataclysmConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("cataclysm-config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("cataclysm-realism.json");

    private static CataclysmConfig INSTANCE = new CataclysmConfig();

    public String qualityPreset = "HIGH"; // LOW, MEDIUM, HIGH, ULTRA
    public boolean autoCycleDisasters = true;
    public int autoCycleIntervalSeconds = 240;
    public int minIntensity = 1;
    public int maxIntensity = 5;
    public boolean enableBlockDestruction = true;
    public boolean enableStructuralCollapse = true;
    public boolean enableVolumetricFlooding = true;
    public boolean enableThermalFireSpread = true;
    public boolean enableSpeedOfSoundThunder = true;
    public boolean enableDisasterChaining = true;
    public boolean enableHudTelemetry = true;
    public boolean enableEasAlerts = true;

    // Physics tick budgets (prevents lag spikes during EF5 + earthquake + tsunami)
    public int maxStructuralNodesPerTick = 220;
    public int maxFireCellsPerTick = 120;
    public int maxWaterCellsPerTick = 320;
    public int maxGranularUpdatesPerTick = 180;
    public int maxDebrisEntities = 240;
    public int maxParticlesPerTick = 160;
    public int windMacroCellSize = 8;

    // Multi-stage timing (seconds)
    public int defaultPrecursorSeconds = 18;
    public int defaultPeakSeconds = 60;
    public int defaultAftermathSeconds = 25;

    // Audio & Camera
    public float cameraShakeScale = 1.0f;
    public float masterDisasterVolume = 1.0f;

    public static CataclysmConfig get() {
        return INSTANCE;
    }

    public void applyPreset(String preset) {
        String p = preset.toUpperCase();
        this.qualityPreset = p;
        switch (p) {
            case "LOW" -> {
                maxStructuralNodesPerTick = 80;
                maxFireCellsPerTick = 50;
                maxWaterCellsPerTick = 120;
                maxGranularUpdatesPerTick = 70;
                maxDebrisEntities = 80;
                maxParticlesPerTick = 60;
            }
            case "MEDIUM" -> {
                maxStructuralNodesPerTick = 150;
                maxFireCellsPerTick = 85;
                maxWaterCellsPerTick = 220;
                maxGranularUpdatesPerTick = 120;
                maxDebrisEntities = 150;
                maxParticlesPerTick = 110;
            }
            case "ULTRA" -> {
                maxStructuralNodesPerTick = 380;
                maxFireCellsPerTick = 220;
                maxWaterCellsPerTick = 520;
                maxGranularUpdatesPerTick = 300;
                maxDebrisEntities = 420;
                maxParticlesPerTick = 260;
            }
            default -> {
                this.qualityPreset = "HIGH";
                maxStructuralNodesPerTick = 220;
                maxFireCellsPerTick = 120;
                maxWaterCellsPerTick = 320;
                maxGranularUpdatesPerTick = 180;
                maxDebrisEntities = 240;
                maxParticlesPerTick = 160;
            }
        }
        save();
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                CataclysmConfig loaded = GSON.fromJson(json, CataclysmConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                    LOGGER.info("Loaded Cataclysm Realism config (preset={})", INSTANCE.qualityPreset);
                    return;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed reading config, regenerating defaults: {}", e.getMessage());
            }
        }
        INSTANCE = new CataclysmConfig();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            LOGGER.warn("Failed saving config: {}", e.getMessage());
        }
    }
}
