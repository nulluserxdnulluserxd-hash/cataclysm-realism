package com.cataclysm.realism.entity;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.physics.WindFieldEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
 * Experiences aerodynamic drag, lift inside vortex cores, kinetic impact damage,
 * dust trails, and realistic fracturing/re-placement on landing.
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
        DebrisBlockEntity e = new DebrisBlockEntity(EntityType.FALLING_BLOCK, level);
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
        Level lvl = this.level();
        if (lvl instanceof ServerLevel serverLevel) {
            WindFieldEngine wind = CataclysmMod.getDirector().getWindEngine();
            Vec3 w = wind.sampleWindMs(getX(), getY(), getZ());
            Vec3 vel = getDeltaMovement();
            double drag = 0.045;
            double ax = (w.x / 20.0 - vel.x) * drag;
            double ay = (w.y / 20.0 - vel.y) * drag * 0.65 - 0.04;
            double az = (w.z / 20.0 - vel.z) * drag;
            setDeltaMovement(vel.add(ax, ay, az).scale(0.985));

            double speed = getDeltaMovement().length();
            if (speed > 0.45 && (lifeTicks % 4 == 0)) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (speed > 0.38 && (lifeTicks % 3 == 0)) {
                AABB hitBox = this.getBoundingBox().inflate(0.35);
                List<Entity> targets = serverLevel.getEntities(this, hitBox, e -> e instanceof LivingEntity);
                for (Entity t : targets) {
                    float dmg = (float) Math.min(18.0, speed * speed * 9.5);
                    t.hurt(serverLevel.damageSources().fallingBlock(this), dmg);
                }
            }

            if (this.onGround() && lifeTicks > 8) {
                BlockPos landPos = this.blockPosition();
                if (serverLevel.getBlockState(landPos).isAir()) {
                    serverLevel.setBlock(landPos, getBlockState(), 3);
                }
                this.discard();
                return;
            }
        }
        setYRot(getYRot() + spinYaw);
        setXRot(getXRot() + spinPitch);
        super.tick();
    }

    public float getSpinRoll() {
        return spinRoll * lifeTicks;
    }
}
