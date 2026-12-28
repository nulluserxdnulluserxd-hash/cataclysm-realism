package com.cataclysm.realism.entity;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.physics.ExplosionShockwaveEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ballistic volcanic lava-bomb helper (no custom EntityType registration required).
 * Simulates a short arc under local wind and detonates on impact with ground/blocks.
 * Avoids 26.x ThrowableItemProjectile package / EntityTypes casting issues.
 */
public final class LavaBombEntity {
    private LavaBombEntity() {}

    /**
 * Fire a lava bomb along a ballistic path and detonate at the projected impact.
 * Returns null (not an Entity) — callers should not addFreshEntity the result.
 */
    public static LavaBombEntity spawn(ServerLevel level, Vec3 origin, Vec3 velocity) {
        // Integrate a short ballistic arc (gravity + wind)
        Vec3 pos = origin;
        Vec3 vel = velocity;
        for (int step = 0; step < 40; step++) {
            Vec3 wind = CataclysmMod.getDirector().getWindEngine()
                    .sampleWindMs(pos.x, pos.y, pos.z);
            vel = vel.add(wind.x * 0.0012, -0.04, wind.z * 0.0012);
            pos = pos.add(vel);

            if (step % 3 == 0) {
                level.sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 1, 0.1, 0.1, 0.1, 0.01);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 0.2, pos.z, 1, 0.15, 0.15, 0.15, 0.02);
            }

            BlockPos bp = BlockPos.containing(pos);
            if (level.isLoaded(bp) && !level.getBlockState(bp).isAir()) {
                detonate(level, pos);
                return null;
            }
            if (pos.y < level.getMinY() + 1) {
                detonate(level, pos);
                return null;
            }
        }
        detonate(level, pos);
        return null;
    }

    private static void detonate(ServerLevel level, Vec3 hit) {
        ExplosionShockwaveEngine.detonate(
                level, hit, 3.8, 0.35, true,
                CataclysmMod.getDirector().getStructuralEngine(),
                CataclysmMod.getDirector().getWindEngine()
        );
        BlockPos bp = BlockPos.containing(hit);
        if (level.isLoaded(bp)) {
            level.setBlock(bp, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y, hit.z, 1, 0, 0, 0, 0);
    }
}
