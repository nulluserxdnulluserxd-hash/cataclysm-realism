package com.cataclysm.realism.physics;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.entity.DebrisBlockEntity;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Budgeted BFS structural integrity & progressive collapse solver.
 * When supporting columns are removed by earthquakes, explosions, sinkholes, or tornadoes,
 * neighboring blocks are enqueued and tested against their material's max cantilever span.
 * Unsupported blocks detach as spinning DebrisBlockEntity projectiles with dust & impact damage.
 */
public final class StructuralIntegrityEngine {
    private static final int MAX_SEARCH_NODES = 64;
    private final Deque<BlockPos> dirtyQueue = new ArrayDeque<>();
    private final Set<Long> queuedKeys = new HashSet<>();

    public void enqueueNeighbors(BlockPos origin) {
        if (!CataclysmConfig.get().enableStructuralCollapse) return;
        for (Direction dir : Direction.values()) {
            enqueue(origin.relative(dir));
        }
        enqueue(origin.above(2));
    }

    public void enqueue(BlockPos pos) {
        if (!CataclysmConfig.get().enableStructuralCollapse) return;
        long key = pos.asLong();
        if (queuedKeys.add(key)) {
            dirtyQueue.addLast(pos.immutable());
        }
    }

    public void tick(ServerLevel level, WindFieldEngine windEngine) {
        if (!CataclysmConfig.get().enableStructuralCollapse || !CataclysmConfig.get().enableBlockDestruction) {
            dirtyQueue.clear();
            queuedKeys.clear();
            return;
        }
        int budget = CataclysmConfig.get().maxStructuralNodesPerTick;
        int processed = 0;

        while (processed < budget && !dirtyQueue.isEmpty()) {
            BlockPos pos = dirtyQueue.pollFirst();
            queuedKeys.remove(pos.asLong());
            processed++;

            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;

            MaterialResistance.Props props = MaterialResistance.classify(state);
            if (props.indestructible()) continue;

            if (!hasStructuralSupport(level, pos, props.structuralSpan())) {
                detachAsDebris(level, pos, state, windEngine);
                // Cascade stability check upward and sideways
                for (Direction d : Direction.values()) {
                    if (d != Direction.DOWN) enqueue(pos.relative(d));
                }
            }
        }
    }

    private boolean hasStructuralSupport(ServerLevel level, BlockPos start, int maxSpan) {
        if (maxSpan <= 0) return false;
        // Fast check: directly resting on a solid block below
        BlockPos below = start.below();
        BlockState belowState = level.getBlockState(below);
        if (MaterialResistance.isGroundedAnchor(belowState)) return true;

        ArrayDeque<long[]> queue = new ArrayDeque<>();
        HashSet<Long> visited = new HashSet<>();
        queue.add(new long[]{start.asLong(), 0});
        visited.add(start.asLong());
        int expanded = 0;

        while (!queue.isEmpty() && expanded < MAX_SEARCH_NODES) {
            long[] entry = queue.pollFirst();
            BlockPos cur = BlockPos.of(entry[0]);
            int dist = (int) entry[1];
            expanded++;

            // Vertical load transfer to solid block underneath resets span cost
            BlockPos down = cur.below();
            BlockState downState = level.getBlockState(down);
            if (MaterialResistance.isGroundedAnchor(downState)) return true;
            if (!downState.isAir() && downState.getFluidState().isEmpty()) {
                long dk = down.asLong();
                if (visited.add(dk)) {
                    queue.addFirst(new long[]{dk, dist});
                }
            }

            if (dist >= maxSpan) continue;

            for (Direction h : Direction.Plane.HORIZONTAL) {
                BlockPos next = cur.relative(h);
                long nk = next.asLong();
                if (!visited.add(nk) || !level.isLoaded(next)) continue;
                BlockState ns = level.getBlockState(next);
                if (ns.isAir() || !ns.getFluidState().isEmpty()) continue;
                if (MaterialResistance.isGroundedAnchor(ns)) return true;
                queue.addLast(new long[]{nk, dist + 1});
            }
        }
        return false;
    }

    public static void detachAsDebris(ServerLevel level, BlockPos pos, BlockState state, WindFieldEngine windEngine) {
        Vec3 wind = windEngine.sampleWindMs(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        DebrisBlockEntity debris = DebrisBlockEntity.create(
                level,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                state,
                wind.scale(0.035)
        );
        level.addFreshEntity(debris);
    }

    public int getPendingCount() {
        return dirtyQueue.size();
    }
}
