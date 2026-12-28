package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.util.MaterialResistance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Karst Sinkhole & Landslide: subsurface dissolution precursor tremors followed by
 * catastrophic concentric collapse shaft and cascading structural overhang failures.
 */
public final class SinkholeDisaster extends DisasterInstance {
    private int currentLayer = 0;

    public SinkholeDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.SINKHOLE, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        double maxRadius = 4.5 + intensity * 1.8;
        int maxDepth = 10 + intensity * 3;

        if (phase == DisasterPhase.PRECURSOR) {
            if (ageTicks % 12 == 0) {
                director.broadcastCameraShake(epicenter, 36.0, 0.22f);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        epicenter.x, epicenter.y + 0.5, epicenter.z, 4, maxRadius * 0.4, 0.2, maxRadius * 0.4, 0.02);
            }
            return;
        }

        if (CataclysmConfig.get().enableBlockDestruction && (ageTicks % 6 == 0) && currentLayer < maxDepth) {
            double layerRadius = maxRadius * (1.0 - (currentLayer / (double) (maxDepth + 3)) * 0.35);
            int rInt = (int) Math.ceil(layerRadius);
            int y = (int) Math.floor(epicenter.y) - currentLayer;
            for (int ox = -rInt; ox <= rInt; ox++) {
                for (int oz = -rInt; oz <= rInt; oz++) {
                    if (ox * ox + oz * oz > layerRadius * layerRadius) continue;
                    BlockPos p = new BlockPos((int) Math.floor(epicenter.x) + ox, y, (int) Math.floor(epicenter.z) + oz);
                    if (!level.isLoaded(p)) continue;
                    BlockState bs = level.getBlockState(p);
                    if (!bs.isAir() && !MaterialResistance.classify(bs).indestructible()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        director.getStructuralEngine().enqueueNeighbors(p);
                    }
                }
            }
            // 26.x SoundEvents: STONE_BREAK / GRAVEL_BREAK constants removed — use ANVIL_LAND
            level.playSound(null, epicenter.x, y, epicenter.z,
                    SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.2f, 0.45f);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    epicenter.x, epicenter.y + 0.5, epicenter.z, 8, layerRadius * 0.6, 0.4, layerRadius * 0.6, 0.04);
            currentLayer++;
        }
    }
}
