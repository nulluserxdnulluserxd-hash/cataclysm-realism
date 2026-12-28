package com.cataclysm.realism.physics;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Thermal conduction, wind-biased wildfire spread, crown-fire jumping,
 * long-range ember spotting, and water/rain extinguishing physics.
 */
public final class ThermalFireEngine {
    private final Deque<BlockPos> activeHotCells = new ArrayDeque<>();
    private final Set<Long> queuedKeys = new HashSet<>();

    public void igniteCell(BlockPos pos) {
        if (!CataclysmConfig.get().enableThermalFireSpread) return;
        long key = pos.asLong();
        if (queuedKeys.add(key)) {
            activeHotCells.addLast(pos.immutable());
        }
    }

    public void tick(ServerLevel level, WindFieldEngine windEngine, boolean heavyRain) {
        if (!CataclysmConfig.get().enableThermalFireSpread) {
            activeHotCells.clear();
            queuedKeys.clear();
            return;
        }
        int budget = CataclysmConfig.get().maxFireCellsPerTick;
        int processed = 0;
        RandomSource rand = level.getRandom();

        while (processed < budget && !activeHotCells.isEmpty()) {
            BlockPos pos = activeHotCells.pollFirst();
            queuedKeys.remove(pos.asLong());
            processed++;

            if (!level.isLoaded(pos)) continue;

            // Rain cools and extinguishes exposed flames
            if (heavyRain && level.canSeeSky(pos) && rand.nextFloat() < 0.35f) {
                if (level.getBlockState(pos).is(Blocks.FIRE)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
                continue;
            }

            Vec3 wind = windEngine.sampleWindMs(pos.getX(), pos.getY(), pos.getZ());
            double windSpeed = wind.horizontalDistance();
            Vec3 windDir = windSpeed > 0.2 ? new Vec3(wind.x / windSpeed, 0.0, wind.z / windSpeed) : Vec3.ZERO;

            // Spread bias strongly follows wind vector & uphill slopes
            for (Direction dir : Direction.values()) {
                BlockPos target = pos.relative(dir);
                if (!level.isLoaded(target)) continue;
                BlockState state = level.getBlockState(target);
                if (!MaterialResistance.classify(state).flammable()) continue;

                double alignment = dir.getStepX() * windDir.x + dir.getStepZ() * windDir.z;
                double uphillBonus = dir == Direction.UP ? 0.22 : 0.0;
                double prob = 0.08 + Math.max(0.0, alignment) * Math.min(0.45, windSpeed * 0.025) + uphillBonus;

                if (rand.nextDouble() < prob) {
                    BlockPos firePos = target.above();
                    if (level.getBlockState(firePos).isAir()) {
                        level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                        igniteCell(firePos);
                    }
                    // Register convective updraft for fire-whirls
                    windEngine.registerThermal(new WindFieldEngine.ThermalSource(
                            target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5,
                            9.0, Math.min(18.0, 4.0 + windSpeed * 0.4), 140.0
                    ));
                }
            }

            // Ember spotting downwind (jumps rivers & roads during intense wind)
            if (windSpeed > 8.0 && rand.nextFloat() < 0.14f) {
                int dist = 6 + rand.nextInt(14);
                int ex = pos.getX() + (int) Math.round(windDir.x * dist) + rand.nextInt(5) - 2;
                int ez = pos.getZ() + (int) Math.round(windDir.z * dist) + rand.nextInt(5) - 2;
                int ey = pos.getY() + rand.nextInt(5) - 1;
                BlockPos spot = new BlockPos(ex, ey, ez);
                if (level.isLoaded(spot) && level.getBlockState(spot).isAir()) {
                    BlockState below = level.getBlockState(spot.below());
                    if (MaterialResistance.classify(below).flammable()) {
                        level.setBlock(spot, Blocks.FIRE.defaultBlockState(), 3);
                        igniteCell(spot);
                    }
                }
            }
        }
    }

    public int getActiveCount() {
        return activeHotCells.size();
    }
}
