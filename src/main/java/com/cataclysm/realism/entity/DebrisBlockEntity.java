package com.cataclysm.realism.entity;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.physics.WindFieldEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Detached voxel debris carried by tornadoes, blasts, earthquakes, and structural collapses.
 */
public final class DebrisBlockEntity extends FallingBlockEntity {
    private BlockState debrisState = Blocks.COBBLESTONE.defaultBlockState();
    private float spinYaw = 0f;
    private float spinPitch = 0f;
    private float spinRoll = 0f;
    private int lifeTicks = 0;
    private static final int MAX_LIFE_TICKS = 220;

    public DebrisBlockEntity(EntityType<? extends FallingBlockEntity> type, Level level) {
        super(type, level);
        this.dropItem = true;
        this.time = 1;
    }

    public static DebrisBlockEntity create(ServerLevel level, double x, double y, double z,
                                           BlockState state, Vec3 initialVelocity) {
        DebrisBlockEntity e = new DebrisBlockEntity(EntityTypes.FALLING_BLOCK, level);
        e.debrisState = (state != null && !state.isAir()) ? state : Blocks.COBBLESTONE.defaultBlockState();
        e.setPos(x, y, z);
        e.setDeltaMovement(initialVelocity);
        e.spinYaw = (level.getRandom().nextFloat() - 0.5f) * 28f;
        e.spinPitch = (level.getRandom().nextFloat() - 0.5f) * 24f;
        e.spinRoll = (level.getRandom().nextFloat() - 0.5f) * 24f;
        return e;
    }

    @Override
    public BlockState getBlockState() {
        return debrisState != null ? debrisState : super.getBlockState();
    }

    @Override
    public void tick() {
        lifeTicks++;
        if (lifeTicks > MAX_LIFE_TICKS) {
            this.discard();
            return;
        }
        super.tick();
        if (!(this.level() instanceof ServerLevel sl)) return;

        // Aerodynamic drag and wind carry
        Vec3 wind = CataclysmMod.getDirector().getWindEngine().sampleWindMs(getX(), getY(), getZ());
        Vec3 vel = getDeltaMovement();
        setDeltaMovement(vel.scale(0.985).add(wind.x * 0.004, wind.y * 0.002, wind.z * 0.004));
        hasImpulse = true;

        if (lifeTicks % 4 == 0) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        }

        // Impact damage to nearby living entities
        if (vel.lengthSqr() > 0.35) {
            AABB box = getBoundingBox().inflate(0.35);
            List<Entity> hits = sl.getEntities(this, box, ent -> ent instanceof LivingEntity && ent != this);
            for (Entity hit : hits) {
                float dmg = (float) Math.min(12.0, vel.length() * 4.5);
                hit.hurt(sl.damageSources().fallingBlock(this), dmg);
            }
        }
    }
}
