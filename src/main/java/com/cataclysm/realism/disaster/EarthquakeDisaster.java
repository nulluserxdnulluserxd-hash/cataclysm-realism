package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.physics.SeismicWaveModel;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Tectonic Earthquake powered by SeismicWaveModel: fast vertical P-wave jolt,
 * devastating delayed horizontal S-wave shear, Rayleigh rolling liquefaction,
 * tectonic surface fissures, and cascading structural collapse waves.
 */
public final class EarthquakeDisaster extends DisasterInstance {
    private boolean triggeredTsunamiChain = false;

    public EarthquakeDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.EARTHQUAKE, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        double elapsedSec = ageTicks / 20.0;
        SeismicWaveModel.SeismicReading reading = SeismicWaveModel.sample(16.0, elapsedSec, intensity, envelope);
        float trauma = (float) Math.min(1.0, reading.pWaveAmplitude() + reading.sWaveAmplitude());
        director.broadcastCameraShake(epicenter, 108.0 + intensity * 26.0, trauma);

        if (phase != DisasterPhase.PRECURSOR && CataclysmConfig.get().enableBlockDestruction && (ageTicks % 3 == 0)) {
            int fissures = 2 + intensity;
            double maxR = Math.min(72.0, elapsedSec * SeismicWaveModel.S_WAVE_SPEED_BLOCKS_PER_SEC * 0.45);
            for (int i = 0; i < fissures; i++) {
                double ang = rand.nextDouble() * Math.PI * 2.0;
                double r = rand.nextDouble() * maxR;
                int fx = (int) Math.floor(epicenter.x + Math.cos(ang) * r);
                int fz = (int) Math.floor(epicenter.z + Math.sin(ang) * r);
                int fy = level.getHeight(Heightmap.Types.WORLD_SURFACE, fx, fz) - 1;
                BlockPos pos = new BlockPos(fx, fy, fz);
                if (!level.isLoaded(pos)) continue;

                BlockState bs = level.getBlockState(pos);
                if (MaterialResistance.classify(bs).indestructible()) continue;

                // Soil liquefaction converts loose wet sand/dirt near ground into mud/slurry
                if (reading.liquefactionRisk() && (bs.is(Blocks.SAND) || bs.is(Blocks.DIRT))) {
                    level.setBlock(pos, Blocks.MUD.defaultBlockState(), 3);
                    director.getGranularEngine().enqueue(pos);
                } else if (rand.nextFloat() < 0.25f * envelope) {
                    int depth = 1 + rand.nextInt(intensity + 1);
                    for (int d = 0; d < depth; d++) {
                        BlockPos crack = pos.below(d);
                        if (!MaterialResistance.classify(level.getBlockState(crack)).indestructible()) {
                            level.setBlock(crack, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            fx + 0.5, fy + 1.0, fz + 0.5, 4, 0.8, 0.5, 0.8, 0.03);
                }
                director.getStructuralEngine().enqueueNeighbors(pos);
                director.getGranularEngine().enqueue(pos);
            }
        }

        // Chain offshore megathrust earthquake into Tsunami
        if (CataclysmConfig.get().enableDisasterChaining && !triggeredTsunamiChain
                && intensity >= 3 && phase == DisasterPhase.ACTIVE_PEAK && ageTicks == precursorEndTick + 80) {
            BlockPos ep = BlockPos.containing(epicenter);
            if (level.isLoaded(ep) && !level.getFluidState(ep.below()).isEmpty()) {
                triggeredTsunamiChain = true;
                director.startDisaster(level, DisasterType.TSUNAMI, Math.min(5, intensity), epicenter);
            }
        }

        if (ageTicks % 22 == 0) {
            level.playSound(null, epicenter.x, epicenter.y, epicenter.z,
                    SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.9f * (float) envelope, 0.32f);
        }
    }
}
