package com.cataclysm.realism.disaster;

import com.cataclysm.realism.physics.ShelterProtectionChecker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Polar Blizzard & Hailstorm: arctic temperature plunge (-18 to -34 C), wind-chill freezing
 * on unsheltered players, horizontal whiteout snow drift, snow accumulation, and water freezing.
 */
public final class BlizzardDisaster extends DisasterInstance {
    public BlizzardDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.BLIZZARD, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        Vec3 wind = director.getWindEngine().getBaseWindMs();

        if (ageTicks % 2 == 0) {
            int count = 6 + intensity * 3;
            for (int i = 0; i < count; i++) {
                double px = epicenter.x + (rand.nextDouble() - 0.5) * 44.0;
                double pz = epicenter.z + (rand.nextDouble() - 0.5) * 44.0;
                double py = epicenter.y + 2.0 + rand.nextDouble() * 14.0;
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        px, py, pz, 1, wind.x * 0.08, -0.15, wind.z * 0.08, 0.08);
            }
        }

        // Authentic wind-chill hypothermia freezing for exposed players
        if (phase != DisasterPhase.PRECURSOR && (ageTicks % 10 == 0)) {
            for (ServerPlayer player : level.players()) {
                double shelter = ShelterProtectionChecker.computeShelterFactor(level, player);
                if (shelter < 0.65) {
                    int freezeAdd = (int) Math.round((1.0 - shelter) * (4 + intensity * 2) * envelope);
                    player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 40,
                            player.getTicksFrozen() + freezeAdd));
                }
            }
        }

        // Accumulate snow & freeze exposed water
        if (phase != DisasterPhase.PRECURSOR && (ageTicks % 8 == 0)) {
            int samples = 4 + intensity * 2;
            for (int i = 0; i < samples; i++) {
                int sx = (int) Math.floor(epicenter.x + (rand.nextDouble() - 0.5) * 56.0);
                int sz = (int) Math.floor(epicenter.z + (rand.nextDouble() - 0.5) * 56.0);
                int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE, sx, sz);
                BlockPos top = new BlockPos(sx, sy, sz);
                if (!level.isLoaded(top)) continue;
                BlockPos below = top.below();
                if (level.getBlockState(below).is(Blocks.WATER)) {
                    level.setBlock(below, Blocks.ICE.defaultBlockState(), 3);
                } else if (level.getBlockState(top).isAir() && level.getBlockState(below).isSolid()) {
                    level.setBlock(top, Blocks.SNOW.defaultBlockState(), 3);
                }
            }
        }
    }
}
