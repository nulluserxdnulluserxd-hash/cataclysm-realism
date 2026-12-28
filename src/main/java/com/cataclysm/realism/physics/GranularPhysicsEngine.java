package com.cataclysm.realism.physics;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Angle-of-repose granular sliding for sand, gravel, snow, volcanic ash, and rain-saturated mudslides.
 */
public final class GranularPhysicsEngine {
    private final Deque<BlockPos> queue = new ArrayDeque<>();
    private final Set<Long> queuedKeys = new HashSet<>();

    public void enqueue(BlockPos pos) {
        long key = pos.asLong();
        if (queuedKeys.add(key)) {
            queue.addLast(pos.immutable());
        }
    }

    public void tick(ServerLevel level) {
        int budget = CataclysmConfig.get().maxGranularUpdatesPerTick;
        int processed = 0;
        RandomSource rand = level.getRandom();

        while (processed < budget && !queue.isEmpty()) {
            BlockPos pos = queue.pollFirst();
            queuedKeys.remove(pos.asLong());
            processed++;

            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!MaterialResistance.classify(state).granular()) continue;

            BlockPos below = pos.below();
            if (level.getBlockState(below).isAir()) {
                level.setBlock(below, state, 3);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                enqueue(below);
                enqueue(pos.above());
                continue;
            }

            // Angle-of-repose diagonal slide
            Direction[] dirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
            int start = rand.nextInt(dirs.length);
            for (int i = 0; i < dirs.length; i++) {
                Direction d = dirs[(start + i) % dirs.length];
                BlockPos side = pos.relative(d);
                BlockPos sideDown = side.below();
                if (level.isLoaded(sideDown)
                        && level.getBlockState(side).isAir()
                        && level.getBlockState(sideDown).isAir()) {
                    level.setBlock(sideDown, state, 3);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    enqueue(sideDown);
                    enqueue(pos.above());
                    break;
                }
            }
        }
    }
}
