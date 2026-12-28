package com.cataclysm.realism.disaster;

import com.cataclysm.realism.physics.WindFieldEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Wind-Driven Firestorm Wildfire: convective thermal updraft plumes, fire-whirls,
 * and long-range downwind glowing ember spotting.
 */
public final class WildfireDisaster extends DisasterInstance {
    private boolean seeded = false;

    public WildfireDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.WILDFIRE, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        director.getWindEngine().registerThermal(new WindFieldEngine.ThermalSource(
                epicenter.x, epicenter.y, epicenter.z, 22.0 + intensity * 6.0, 14.0 * envelope, 220.0 * envelope
        ));

        if (!seeded && phase == DisasterPhase.ACTIVE_PEAK) {
            seeded = true;
            for (int i = 0; i < 6 + intensity * 3; i++) {
                int ox = rand.nextInt(18) - 9;
                int oz = rand.nextInt(18) - 9;
                int fx = (int) Math.floor(epicenter.x + ox);
                int fz = (int) Math.floor(epicenter.z + oz);
                int fy = level.getHeight(Heightmap.Types.WORLD_SURFACE, fx, fz);
                BlockPos p = new BlockPos(fx, fy, fz);
                if (level.isLoaded(p) && level.getBlockState(p).isAir()) {
                    level.setBlock(p, Blocks.FIRE.defaultBlockState(), 3);
                    director.getFireEngine().igniteCell(p);
                }
            }
        }

        if (ageTicks % 3 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    epicenter.x, epicenter.y + 4.0, epicenter.z, 5, 8.0, 2.0, 8.0, 0.08);
            level.sendParticles(ParticleTypes.FLAME,
                    epicenter.x, epicenter.y + 1.5, epicenter.z, 6, 9.0, 1.0, 9.0, 0.04);
        }
    }
}
