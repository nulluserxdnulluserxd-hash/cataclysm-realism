package com.cataclysm.realism.disaster;

import com.cataclysm.realism.disaster.DisasterDirector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Karst-style progressive sinkhole: layered collapse of soft sediment into a conical void.
 */
public final class SinkholeDisaster extends DisasterInstance {
    private int currentLayer = 0;
    private final int maxLayers;

    public SinkholeDisaster(double intensity, Vec3 epicenter) {
        super(DisasterType.SINKHOLE, intensity, epicenter);
        this.maxLayers = 4 + (int) (intensity * 2.5);
    }

    @Override
    protected void onStart(ServerLevel level, DisasterDirector director) {
        level.playSound(null, epicenter.x, epicenter.y, epicenter.z,
                SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.8f, 0.55f);
    }

    @Override
    protected void tickActive(ServerLevel level, DisasterDirector director, double envelope) {
        if (currentLayer >= maxLayers) return;
        if (ageTicks % 12 != 0) return;

        double layerRadius = 2.5 + currentLayer * (1.4 + intensity * 0.35);
        int y = (int) Math.floor(epicenter.y) - currentLayer;
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (int ox = (int) -layerRadius; ox <= layerRadius; ox++) {
            for (int oz = (int) -layerRadius; oz <= layerRadius; oz++) {
                if (ox * ox + oz * oz > layerRadius * layerRadius) continue;
                mpos.set((int) epicenter.x + ox, y, (int) epicenter.z + oz);
                if (!level.isLoaded(mpos)) continue;
                BlockState bs = level.getBlockState(mpos);
                if (!bs.isAir() && bs.getDestroySpeed(level, mpos) < 25.0f) {
                    level.setBlock(mpos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        level.playSound(null, epicenter.x, y, epicenter.z,
                SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 2.2f, 0.45f);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                epicenter.x, epicenter.y + 0.5, epicenter.z, 8, layerRadius * 0.6, 0.4, layerRadius * 0.6, 0.04);
        currentLayer++;
    }
}
