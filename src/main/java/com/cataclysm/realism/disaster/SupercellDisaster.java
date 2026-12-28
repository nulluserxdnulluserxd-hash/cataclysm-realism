package com.cataclysm.realism.disaster;

import com.cataclysm.realism.disaster.DisasterDirector;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Supercell thunderstorm with rotating mesocyclone, heavy precip, and speed-of-sound lightning.
 */
public final class SupercellDisaster extends DisasterInstance {
    private final Random rand = new Random();

    public SupercellDisaster(double intensity, Vec3 epicenter) {
        super(DisasterType.SUPERCELL, intensity, epicenter);
    }

    @Override
    protected void onStart(ServerLevel level, DisasterDirector director) {
        level.setRainLevel(1.0f);
        level.setThunderLevel(1.0f);
        level.playSound(null, epicenter.x, epicenter.y, epicenter.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4.0f, 0.85f);
    }

    @Override
    protected void tickActive(ServerLevel level, DisasterDirector director, double envelope) {
        // Occasional CG lightning near mesocyclone
        if (ageTicks % 35 == 0 && rand.nextFloat() < 0.55f + intensity * 0.08f) {
            double ox = (rand.nextDouble() - 0.5) * (28.0 + intensity * 10.0);
            double oz = (rand.nextDouble() - 0.5) * (28.0 + intensity * 10.0);
            double x = epicenter.x + ox;
            double z = epicenter.z + oz;
            double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, (int) x, (int) z);
            LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.setPos(x, y, z);
                level.addFreshEntity(bolt);
            }
        }

        if (ageTicks % 8 == 0) {
            level.sendParticles(ParticleTypes.CLOUD,
                    epicenter.x, epicenter.y + 24, epicenter.z,
                    18, 16, 6, 16, 0.02);
            level.sendParticles(ParticleTypes.RAIN,
                    epicenter.x, epicenter.y + 12, epicenter.z,
                    40, 20, 8, 20, 0.4);
        }

        if (ageTicks % 40 == 0) {
            level.playSound(null, epicenter.x, epicenter.y + 10, epicenter.z,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                    (float) (2.2 + intensity * 0.4), 0.7f + rand.nextFloat() * 0.3f);
        }
    }
}
