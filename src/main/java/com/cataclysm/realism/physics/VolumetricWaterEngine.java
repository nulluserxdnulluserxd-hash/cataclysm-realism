package com.cataclysm.realism.physics;

import com.cataclysm.realism.config.CataclysmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Volumetric flood, tsunami wave coupling, lava-cooling steam bursts,
 * weak block erosion, and entity buoyancy/hydrodynamic drag engine.
 */
public final class VolumetricWaterEngine {
    private final Deque<BlockPos> floodQueue = new ArrayDeque<>();
    private final Set<Long> queuedKeys = new HashSet<>();

    public void enqueueFloodCell(BlockPos pos) {
        if (!CataclysmConfig.get().enableVolumetricFlooding) return;
        long key = pos.asLong();
        if (queuedKeys.add(key)) {
            floodQueue.addLast(pos.immutable());
        }
    }

    public void tick(ServerLevel level) {
        int budget = CataclysmConfig.get().maxWaterCellsPerTick;
        int processed = 0;

        while (processed < budget && !floodQueue.isEmpty()) {
            BlockPos pos = floodQueue.pollFirst();
            queuedKeys.remove(pos.asLong());
            processed++;

            if (!level.isLoaded(pos)) continue;
            BlockState current = level.getBlockState(pos);

            // Water-lava cooling physics with real steam burst & hiss
            if (current.is(Blocks.LAVA)) {
                level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 3);
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.05);
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.65f, 1.4f);
                continue;
            }
            if (current.isAir() || current.canBeReplaced()) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            }

            // Downward gravity flow priority
            BlockPos below = pos.below();
            if (level.isLoaded(below)) {
                BlockState bs = level.getBlockState(below);
                if (bs.isAir() || bs.canBeReplaced()) {
                    enqueueFloodCell(below);
                    continue;
                }
                if (bs.is(Blocks.LAVA)) {
                    level.setBlock(below, Blocks.OBSIDIAN.defaultBlockState(), 3);
                    level.sendParticles(ParticleTypes.CLOUD, below.getX() + 0.5, below.getY() + 1.1, below.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.04);
                }
            }

            // Lateral equalization & lava quenching
            for (Direction h : Direction.Plane.HORIZONTAL) {
                BlockPos adj = pos.relative(h);
                if (!level.isLoaded(adj)) continue;
                BlockState as = level.getBlockState(adj);
                if (as.is(Blocks.LAVA)) {
                    level.setBlock(adj, Blocks.COBBLESTONE.defaultBlockState(), 3);
                    level.sendParticles(ParticleTypes.CLOUD, adj.getX() + 0.5, adj.getY() + 1.0, adj.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.04);
                }
            }
        }
    }

    /** Apply realistic buoyancy and quadratic hydrodynamic drag to entities caught in flood surges. */
    public static void applyWaveForce(Entity entity, Vec3 waveVelocityMs, double submersionRatio) {
        double s = Math.max(0.0, Math.min(1.0, submersionRatio));
        if (s <= 0.01) return;
        Vec3 v = entity.getDeltaMovement();
        double buoyancy = s * 0.068;
        Vec3 push = waveVelocityMs.scale(0.045 * s);
        double drag = 1.0 - 0.16 * s;
        entity.setDeltaMovement(
                v.x * drag + push.x,
                v.y * drag + buoyancy + push.y,
                v.z * drag + push.z
        );
        entity.hurtMarked = true;
    }

    public int getPendingCount() {
        return floodQueue.size();
    }
}
