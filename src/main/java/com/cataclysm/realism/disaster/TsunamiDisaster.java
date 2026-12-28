package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.physics.VolumetricWaterEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Shallow-Water Tsunami / Megatsunami with dramatic coastal drawdown precursor,
 * shoaling wave wall rushing inland, volumetric voxel flooding, and hydrodynamic push forces.
 */
public final class TsunamiDisaster extends DisasterInstance {
    private final double waveDirX;
    private final double waveDirZ;
    private double waveOffset = -48.0;

    public TsunamiDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.TSUNAMI, intensity, epicenter);
        double ang = Math.random() * Math.PI * 2.0;
        this.waveDirX = Math.cos(ang);
        this.waveDirZ = Math.sin(ang);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        double crestSpeed = 0.65 + intensity * 0.14;
        double waveHeight = 6.0 + intensity * 3.0;
        double waveWidth = 36.0 + intensity * 8.0;

        if (phase == DisasterPhase.PRECURSOR) {
            // Coastal drawdown warning particles & rumble
            level.sendParticles(ParticleTypes.SPLASH,
                    epicenter.x, epicenter.y + 1.0, epicenter.z, 8, 12.0, 0.6, 12.0, 0.15);
            return;
        }

        waveOffset += crestSpeed;
        double cx = epicenter.x + waveDirX * waveOffset;
        double cz = epicenter.z + waveDirZ * waveOffset;
        double perpX = -waveDirZ;
        double perpZ = waveDirX;

        // Spawn churning breaking foam wall particles & inject floodwater
        for (int i = -10; i <= 10; i++) {
            double lat = (i / 10.0) * (waveWidth * 0.5);
            double wx = cx + perpX * lat;
            double wz = cz + perpZ * lat;
            int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(wx), (int) Math.floor(wz));
            double topY = Math.max(groundY + 1.0, epicenter.y + waveHeight * envelope);

            level.sendParticles(ParticleTypes.CLOUD, wx, topY, wz, 2, 1.0, 0.8, 1.0, 0.06);
            level.sendParticles(ParticleTypes.SPLASH, wx, groundY + 1.5, wz, 3, 1.0, 1.5, 1.0, 0.25);

            if (CataclysmConfig.get().enableVolumetricFlooding && (ageTicks % 2 == 0) && (i % 2 == 0)) {
                BlockPos base = new BlockPos((int) Math.floor(wx), groundY, (int) Math.floor(wz));
                for (int h = 0; h < Math.min(6, (int) (waveHeight * envelope * 0.5)); h++) {
                    BlockPos p = base.above(h);
                    if (level.isLoaded(p) && (level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced())) {
                        level.setBlock(p, Blocks.WATER.defaultBlockState(), 3);
                        director.getWaterEngine().enqueueFloodCell(p);
                    }
                }
            }
        }

        // Hydrodynamic push & buoyancy force on caught entities
        AABB box = new AABB(cx - waveWidth * 0.6, epicenter.y - 6, cz - waveWidth * 0.6,
                            cx + waveWidth * 0.6, epicenter.y + waveHeight + 6, cz + waveWidth * 0.6);
        List<Entity> caught = level.getEntities((Entity) null, box);
        Vec3 pushMs = new Vec3(waveDirX * (14.0 + intensity * 3.0), 1.5, waveDirZ * (14.0 + intensity * 3.0));
        for (Entity e : caught) {
            VolumetricWaterEngine.applyWaveForce(e, pushMs, 0.85 * envelope);
        }

        if (ageTicks % 22 == 0) {
            level.playSound(null, cx, epicenter.y + 4, cz,
                    SoundEvents.WATER_AMBIENT, SoundSource.WEATHER, 3.0f * (float) envelope, 0.45f);
        }
    }
}
