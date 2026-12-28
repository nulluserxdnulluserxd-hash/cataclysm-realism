package com.cataclysm.realism.disaster;

import com.cataclysm.realism.physics.ExplosionShockwaveEngine;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Supersonic Meteor Impact: blazing atmospheric plasma entry trail during PRECURSOR,
 * blinding airburst flash, tiered impact crater with ballistic ejecta curtain,
 * radial shockwave ring, and prolonged dust/ash fallout.
 */
public final class MeteorDisaster extends DisasterInstance {
    private boolean impacted = false;

    public MeteorDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.METEOR, intensity, epicenter);
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        if (!impacted) {
            double progress = Math.min(1.0, ageTicks / (double) Math.max(1L, precursorEndTick));
            double altitude = (1.0 - progress) * 140.0;
            double offsetX = (1.0 - progress) * 85.0;
            Vec3 pos = new Vec3(epicenter.x + offsetX, epicenter.y + altitude, epicenter.z);

            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 12, 1.5, 1.5, 1.5, 0.12);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 8, 2.0, 2.0, 2.0, 0.08);

            if (progress >= 1.0) {
                impacted = true;
                double radius = 7.0 + intensity * 3.0;
                ExplosionShockwaveEngine.detonate(
                        level, epicenter, radius, 0.32, true,
                        director.getStructuralEngine(), director.getWindEngine()
                );
                director.broadcastCameraShake(epicenter, 180.0, 1.0f);
                level.playSound(null, epicenter.x, epicenter.y, epicenter.z,
                        SoundEvents.GENERIC_EXPLODE, SoundSource.WEATHER, 6.0f, 0.25f);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                        epicenter.x, epicenter.y + 1.0, epicenter.z, 8, 5.0, 3.0, 5.0, 0.2);
            }
        } else if (ageTicks % 5 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    epicenter.x, epicenter.y + 2.0, epicenter.z, 6, 8.0, 4.0, 8.0, 0.05);
        }
    }
}
