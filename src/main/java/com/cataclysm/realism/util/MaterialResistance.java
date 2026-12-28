package com.cataclysm.realism.util;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Physical material properties used across all disaster engines:
 * - windLiftThresholdMs: wind speed (m/s) required to rip/loft a block
 * - structuralSpan: max horizontal cantilever steps before BFS fracture
 * - ignitionTempC: auto-ignition / flashover threshold (Celsius)
 * - granular: participates in angle-of-repose sliding
 * - brittleOverpressureKpa: shockwave pressure needed to shatter (windows/ice/leaves)
 */
public final class MaterialResistance {
    public record Props(
        double windLiftThresholdMs,
        int structuralSpan,
        double ignitionTempC,
        boolean flammable,
        boolean granular,
        boolean indestructible,
        double brittleOverpressureKpa,
        double massKg
    ) {}

    private MaterialResistance() {}

    public static final Props INDESTRUCTIBLE = new Props(999.0, 999, 9999.0, false, false, true, 9999.0, 10000.0);
    public static final Props FOLIAGE        = new Props(18.0, 1, 240.0, true, false, false, 6.0, 15.0);
    public static final Props GLASS          = new Props(26.0, 1, 9999.0, false, false, false, 3.5, 40.0);
    public static final Props SNOW_ASH       = new Props(16.0, 1, 9999.0, false, true, false, 4.0, 80.0);
    public static final Props SOIL_SAND      = new Props(34.0, 2, 9999.0, false, true, false, 28.0, 1450.0);
    public static final Props TIMBER         = new Props(48.0, 4, 290.0, true, false, false, 35.0, 580.0);
    public static final Props MASONRY        = new Props(74.0, 6, 9999.0, false, false, false, 85.0, 2200.0);
    public static final Props REINFORCED     = new Props(115.0, 8, 9999.0, false, false, false, 220.0, 3200.0);
    public static final Props WOOL_FABRIC    = new Props(22.0, 2, 220.0, true, false, false, 8.0, 60.0);

    public static Props classify(BlockState state) {
        if (state == null || state.isAir()) {
            return new Props(0.0, 0, 9999.0, false, false, false, 0.0, 0.0);
        }
        Block b = state.getBlock();
        if (b == Blocks.BEDROCK || b == Blocks.BARRIER || b == Blocks.COMMAND_BLOCK
                || b == Blocks.END_PORTAL_FRAME || b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN) {
            return INDESTRUCTIBLE;
        }
        String name = b.toString().toLowerCase();
        if (name.contains("glass") || name.contains("ice")) {
            return GLASS;
        }
        if (name.contains("leaves") || name.contains("grass") || name.contains("fern")
                || name.contains("flower") || name.contains("sapling") || name.contains("vine")
                || name.contains("crop") || name.contains("wheat") || name.contains("moss")) {
            return FOLIAGE;
        }
        if (name.contains("wool") || name.contains("carpet") || name.contains("hay") || name.contains("banner")) {
            return WOOL_FABRIC;
        }
        if (name.contains("snow") || name.contains("powder_snow")) {
            return SNOW_ASH;
        }
        if (name.contains("sand") || name.contains("gravel") || name.contains("dirt")
                || name.contains("mud") || name.contains("clay") || name.contains("soul_")) {
            return SOIL_SAND;
        }
        if (name.contains("log") || name.contains("plank") || name.contains("wood")
                || name.contains("fence") || name.contains("door") || name.contains("stairs")
                && (name.contains("oak") || name.contains("spruce") || name.contains("birch")
                || name.contains("jungle") || name.contains("acacia") || name.contains("dark_oak")
                || name.contains("mangrove") || name.contains("cherry"))) {
            return TIMBER;
        }
        if (name.contains("iron_block") || name.contains("netherite") || name.contains("deepslate")
                || name.contains("reinforced") || name.contains("anvil")) {
            return REINFORCED;
        }
        if (name.contains("stone") || name.contains("brick") || name.contains("cobble")
                || name.contains("concrete") || name.contains("terracotta") || name.contains("granite")
                || name.contains("diorite") || name.contains("andesite") || name.contains("basalt")) {
            return MASONRY;
        }
        float hardness = 1.5f;
        try {
            hardness = state.getDestroySpeed(null, null);
        } catch (Throwable ignored) {}
        if (hardness < 0f) return INDESTRUCTIBLE;
        if (hardness < 0.6f) return FOLIAGE;
        if (hardness < 1.5f) return TIMBER;
        if (hardness < 4.5f) return MASONRY;
        return REINFORCED;
    }

    public static boolean isGroundedAnchor(BlockState state) {
        if (state.isAir()) return false;
        Block b = state.getBlock();
        return b == Blocks.BEDROCK || b == Blocks.STONE || b == Blocks.DEEPSLATE
                || b == Blocks.OBSIDIAN || b == Blocks.IRON_BLOCK || b == Blocks.DIRT
                || b == Blocks.GRASS_BLOCK || b == Blocks.GRAVEL || b == Blocks.SANDSTONE
                || b == Blocks.GRANITE || b == Blocks.ANDESITE || b == Blocks.DIORITE;
    }
}
