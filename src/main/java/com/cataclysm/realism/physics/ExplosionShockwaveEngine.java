package com.cataclysm.realism.physics;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.entity.DebrisBlockEntity;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fibonacci-sphere raycast blast wave attenuation with overpressure window shattering,
 * tiered crater carving, ballistic ejecta curtains, and radial entity knockback impulse.
 */
public final class ExplosionShockwaveEngine {
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    private ExplosionShockwaveEngine() {}

    public static void detonate(ServerLevel level, Vec3 center, double energyRadius,
                                double ejectaRatio, boolean igniteRim,
                                StructuralIntegrityEngine structuralEngine,
                                WindFieldEngine windEngine) {
        if (!CataclysmConfig.get().enableBlockDestruction) return;

        int rays = (int) Math.min(180, Math.max(48, energyRadius * 10));
        RandomSource rand = level.getRandom();
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (int i = 0; i < rays; i++) {
            double y = 1.0 - (i / (double) (rays - 1)) * 2.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = GOLDEN_ANGLE * i;
            double dx = Math.cos(theta) * r;
            double dz = Math.sin(theta) * r;

            double energy = energyRadius * (0.85 + rand.nextDouble() * 0.3);
            double px = center.x;
            double py = center.y;
            double pz = center.z;

            for (int step = 0; step < (int) (energyRadius * 1.6) && energy > 0.0; step++) {
                px += dx;
                py += y;
                pz += dz;
                mpos.set(Math.floor(px), Math.floor(py), Math.floor(pz));
                if (!level.isLoaded(mpos)) break;

                BlockState state = level.getBlockState(mpos);
                if (state.isAir()) {
                    energy -= 0.42;
                    continue;
                }
                MaterialResistance.Props props = MaterialResistance.classify(state);
                if (props.indestructible()) break;

                double cost = Math.max(0.35, Math.min(3.5, props.massKg() / 800.0));
                if (energy > cost) {
                    if (rand.nextDouble() < ejectaRatio) {
                        Vec3 vel = new Vec3(dx, Math.abs(y) + 0.35, dz).scale(0.55 + rand.nextDouble() * 0.65);
                        DebrisBlockEntity ejecta = DebrisBlockEntity.create(level, px, py, pz, state, vel);
                        level.addFreshEntity(ejecta);
                    }
                    level.setBlock(mpos, Blocks.AIR.defaultBlockState(), 3);
                    structuralEngine.enqueueNeighbors(mpos.immutable());
                } else if (igniteRim && props.flammable() && rand.nextFloat() < 0.28f) {
                    BlockPos above = mpos.above();
                    if (level.getBlockState(above).isAir()) {
                        level.setBlock(above, Blocks.FIRE.defaultBlockState(), 3);
                    }
                }
                energy -= cost * 1.15;
            }
        }

        // Overpressure glass/ice shatter shell out to 2.2x crater radius
        int shatterR = (int) Math.min(28, energyRadius * 2.2);
        BlockPos origin = BlockPos.containing(center);
        for (int ox = -shatterR; ox <= shatterR; ox += 2) {
            for (int oy = -shatterR / 2; oy <= shatterR / 2; oy += 2) {
                for (int oz = -shatterR; oz <= shatterR; oz += 2) {
                    double d = Math.sqrt(ox * ox + oy * oy + oz * oz);
                    if (d > shatterR || d < energyRadius * 0.7) continue;
                    mpos.set(origin.getX() + ox, origin.getY() + oy, origin.getZ() + oz);
                    if (!level.isLoaded(mpos)) continue;
                    BlockState bs = level.getBlockState(mpos);
                    if (MaterialResistance.classify(bs).brittleOverpressureKpa() <= 6.5) {
                        level.setBlock(mpos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        // Radial shockwave entity impulse & thermal blast damage
        double shockR = energyRadius * 2.8;
        AABB box = new AABB(center.x - shockR, center.y - shockR, center.z - shockR,
                            center.x + shockR, center.y + shockR, center.z + shockR);
        List<Entity> entities = level.getEntities((Entity) null, box);
        for (Entity e : entities) {
            Vec3 delta = e.position().subtract(center);
            double dist = Math.max(1.0, delta.length());
            if (dist > shockR) continue;
            double falloff = 1.0 - (dist / shockR);
            Vec3 impulse = delta.normalize().scale(falloff * energyRadius * 0.19).add(0, falloff * 0.65, 0);
            e.setDeltaMovement(e.getDeltaMovement().add(impulse));
            e.hurtMarked = true;
            e.hurt(level.damageSources().explosion(null, null), (float) (falloff * energyRadius * 2.4));
        }

        // Updraft plume above impact crater
        windEngine.registerThermal(new WindFieldEngine.ThermalSource(
                center.x, center.y, center.z, energyRadius * 2.0, 22.0, 320.0
        ));
    }
}
