package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Supercell Thunderstorm: dark anvil sky, slanted torrential rain, microburst gusts,
 * forked cloud-to-ground lightning with realistic speed-of-sound delayed thunder (d / 343 m/s),
 * and flash flooding in low terrain basins.
 */
public final class SupercellDisaster extends DisasterInstance {
    public SupercellDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.SUPERCELL, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        level.setWeatherParameters(0, 600, true, true);

        int strikeInterval = Math.max(18, 95 - intensity * 14);
        if (phase != DisasterPhase.PRECURSOR && (ageTicks % strikeInterval == 0)) {
            double r = rand.nextDouble() * (36.0 + intensity * 12.0);
            double ang = rand.nextDouble() * Math.PI * 2.0;
            int lx = (int) Math.floor(epicenter.x + Math.cos(ang) * r);
            int lz = (int) Math.floor(epicenter.z + Math.sin(ang) * r);
            int ly = level.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
            BlockPos strikePos = new BlockPos(lx, ly, lz);

            if (level.isLoaded(strikePos)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.setPos(lx + 0.5, ly, lz + 0.5);
                    level.addFreshEntity(bolt);
                }
                if (CataclysmConfig.get().enableSpeedOfSoundThunder) {
                    director.queueDelayedThunder(new Vec3(lx + 0.5, ly, lz + 0.5), intensity);
                }
                if (CataclysmConfig.get().enableThermalFireSpread && rand.nextFloat() < 0.35f) {
                    director.getFireEngine().igniteCell(strikePos);
                }
            }
        }
    }
}
