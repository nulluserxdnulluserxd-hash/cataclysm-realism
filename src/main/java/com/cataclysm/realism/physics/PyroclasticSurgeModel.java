package com.cataclysm.realism.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Physical model of a Pyroclastic Density Current (PDC):
 * superheated tephra, ash, and volcanic gas surging radially downslope,
 * charring vegetation, igniting timber, and severely damaging exposed entities.
 */
public final class PyroclasticSurgeModel {
    private PyroclasticSurgeModel() {}

    public static void propagateRing(ServerLevel level, Vec3 vent, double radius, double intensity,
                                     double envelope, ThermalFireEngine fireEngine) {
        if (radius < 4.0 || envelope < 0.25) return;
        int samples = Math.min(36, 12 + (int) (radius * 0.45));
        for (int i = 0; i < samples; i++) {
            double ang = (2.0 * Math.PI * i) / samples;
            double sx = vent.x + Math.cos(ang) * radius;
            double sz = vent.z + Math.sin(ang) * radius;
            int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(sx), (int) Math.floor(sz));
            BlockPos p = new BlockPos((int) Math.floor(sx), sy, (int) Math.floor(sz));
            if (!level.isLoaded(p)) continue;

            level.sendParticles(ParticleTypes.LARGE_SMOKE, sx, sy + 1.2, sz, 2, 1.2, 0.8, 1.2, 0.08);
            level.sendParticles(ParticleTypes.FLAME, sx, sy + 0.6, sz, 1, 0.8, 0.4, 0.8, 0.03);

            // Ignite exposed surface near the leading surge edge
            if (level.getRandom().nextFloat() < 0.14f * envelope && level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.FIRE.defaultBlockState(), 3);
                fireEngine.igniteCell(p);
            }
        }

        // Thermal surge damage to unsheltered living entities inside the ring band
        AABB band = new AABB(vent.x - radius - 3, vent.y - 24, vent.z - radius - 3,
                             vent.x + radius + 3, vent.y + 18, vent.z + radius + 3);
        List<Entity> targets = level.getEntities((Entity) null, band, e -> e instanceof LivingEntity);
        for (Entity e : targets) {
            double dist = Math.hypot(e.getX() - vent.x, e.getZ() - vent.z);
            if (Math.abs(dist - radius) > 4.5) continue;
            double shelter = ShelterProtectionChecker.computeShelterFactor(level, e);
            if (shelter < 0.7) {
                float dmg = (float) ((1.0 - shelter) * (1.8 + intensity * 0.9) * envelope);
                e.hurt(level.damageSources().onFire(), dmg);
                e.igniteForSeconds(3);
            }
        }
    }
}
