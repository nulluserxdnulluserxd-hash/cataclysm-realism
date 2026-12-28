package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.entity.LavaBombEntity;
import com.cataclysm.realism.physics.PyroclasticSurgeModel;
import com.cataclysm.realism.physics.WindFieldEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Plinian Volcanic Eruption: harmonic tremor precursor, towering incandescent ash column,
 * wind-affected ballistic lava bombs, expanding Pyroclastic Density Current (PDC) surges,
 * summit magma pool, and downwind tephra/ash blanket.
 */
public final class VolcanoDisaster extends DisasterInstance {
    private double surgeRadius = 4.0;

    public VolcanoDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.VOLCANO, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        double ventY = epicenter.y + 4.0;

        director.getWindEngine().registerThermal(new WindFieldEngine.ThermalSource(
                epicenter.x, ventY, epicenter.z, 26.0 + intensity * 4.0, 26.0 * envelope + 6.0, 480.0 * envelope
        ));

        level.sendParticles(ParticleTypes.LARGE_SMOKE,
                epicenter.x, ventY + 2.0, epicenter.z, 6 + intensity * 2, 2.5, 4.0, 2.5, 0.14);
        level.sendParticles(ParticleTypes.LAVA,
                epicenter.x, ventY + 1.0, epicenter.z, 3 + intensity, 1.5, 1.2, 1.5, 0.18);

        if (phase != DisasterPhase.PRECURSOR && CataclysmConfig.get().enableBlockDestruction) {
            int interval = Math.max(4, 18 - intensity * 3);
            if (ageTicks % interval == 0) {
                double ang = rand.nextDouble() * Math.PI * 2.0;
                double horiz = 0.25 + rand.nextDouble() * (0.45 + intensity * 0.11);
                double up = 0.72 + rand.nextDouble() * 0.45;
                Vec3 vel = new Vec3(Math.cos(ang) * horiz, up, Math.sin(ang) * horiz);
                level.addFreshEntity(LavaBombEntity.spawn(level, new Vec3(epicenter.x, ventY + 2.0, epicenter.z), vel));
            }

            // Propagate expanding Pyroclastic Density Current surge ring
            if (phase == DisasterPhase.ACTIVE_PEAK && (ageTicks % 6 == 0)) {
                surgeRadius += 1.45 + intensity * 0.25;
                if (surgeRadius > 48.0 + intensity * 8.0) {
                    surgeRadius = 5.0;
                }
                PyroclasticSurgeModel.propagateRing(level, epicenter, surgeRadius, intensity, envelope, director.getFireEngine());
            }

            // Downwind ash fallout
            if (ageTicks % 6 == 0) {
                Vec3 wind = director.getWindEngine().getBaseWindMs();
                double wx = wind.x * 2.8 + (rand.nextDouble() - 0.5) * (24.0 + intensity * 8.0);
                double wz = wind.z * 2.8 + (rand.nextDouble() - 0.5) * (24.0 + intensity * 8.0);
                int ax = (int) Math.floor(epicenter.x + wx);
                int az = (int) Math.floor(epicenter.z + wz);
                int ay = level.getHeight(Heightmap.Types.WORLD_SURFACE, ax, az);
                BlockPos ashPos = new BlockPos(ax, ay, az);
                if (level.isLoaded(ashPos) && level.getBlockState(ashPos).isAir()
                        && !level.getBlockState(ashPos.below()).isAir()) {
                    level.setBlock(ashPos, Blocks.GRAY_CARPET.defaultBlockState(), 3);
                }
            }

            if (ageTicks == precursorEndTick + 2) {
                BlockPos vent = BlockPos.containing(epicenter);
                for (int ox = -2; ox <= 2; ox++) {
                    for (int oz = -2; oz <= 2; oz++) {
                        if (ox * ox + oz * oz <= 5) {
                            BlockPos p = vent.offset(ox, 0, oz);
                            if (level.isLoaded(p)) level.setBlock(p, Blocks.LAVA.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }

        if (ageTicks % 36 == 0) {
            director.broadcastCameraShake(epicenter, 90.0, (float) (0.35 * envelope));
            level.playSound(null, epicenter.x, ventY, epicenter.z,
                    SoundEvents.GENERIC_EXPLODE, SoundSource.WEATHER, 2.5f * (float) envelope, 0.28f);
        }
    }
}
