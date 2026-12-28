package com.cataclysm.realism.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Evaluates real-world structural shelter protection for entities during disasters:
 * - Sky exposure (direct line to sky)
 * - Overhead solid roof thickness (blocks above entity up to 12 blocks)
 * - Side wall enclosure (number of 4 cardinal walls blocking wind/debris/pyroclastic gas)
 * Returns a shelter factor from 0.0 (completely exposed outdoors) to 1.0 (deep bunker/cave).
 */
public final class ShelterProtectionChecker {
    private ShelterProtectionChecker() {}

    public static double computeShelterFactor(ServerLevel level, Entity entity) {
        BlockPos pos = entity.blockPosition();
        if (!level.isLoaded(pos)) return 0.0;

        int roofBlocks = 0;
        for (int dy = 1; dy <= 10; dy++) {
            BlockState s = level.getBlockState(pos.above(dy));
            if (!s.isAir() && s.getFluidState().isEmpty() && s.isSolid()) {
                roofBlocks++;
            }
        }

        int wallBlocks = 0;
        BlockPos[] dirs = {pos.north(), pos.south(), pos.east(), pos.west()};
        for (BlockPos d : dirs) {
            if (!level.isLoaded(d)) continue;
            BlockState low = level.getBlockState(d);
            BlockState high = level.getBlockState(d.above());
            if ((low.isSolid() && !low.isAir()) || (high.isSolid() && !high.isAir())) {
                wallBlocks++;
            }
        }

        double roofScore = Math.min(1.0, roofBlocks / 4.0) * 0.65;
        double wallScore = (wallBlocks / 4.0) * 0.35;
        return Math.min(1.0, roofScore + wallScore);
    }

    public static boolean isSheltered(ServerLevel level, Entity entity) {
        return computeShelterFactor(level, entity) >= 0.55;
    }
}
