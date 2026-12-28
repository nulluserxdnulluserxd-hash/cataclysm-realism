package com.cataclysm.realism.entity;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.physics.ExplosionShockwaveEngine;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Incandescent ballistic volcanic lava bomb ejected during Plinian/Strombolian eruptions.
 * Affected by local wind field; detonates into a small crater, fire ring, and magma splatter.
 * Minecraft 26.x: ThrowableItemProjectile moved to throwableitemprojectile subpackage;
 * entity type constants live on EntityTypes (plural).
 */
public final class LavaBombEntity extends ThrowableItemProjectile {
    public LavaBombEntity(net.minecraft.world.entity.EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    @SuppressWarnings("unchecked")
    public static LavaBombEntity spawn(ServerLevel level, Vec3 origin, Vec3 velocity) {
        LavaBombEntity bomb = new LavaBombEntity(
                (net.minecraft.world.entity.EntityType<? extends ThrowableItemProjectile>) (net.minecraft.world.entity.EntityType<?>) EntityTypes.SNOWBALL,
                level
        );
        bomb.setPos(origin.x, origin.y, origin.z);
        bomb.setDeltaMovement(velocity);
        return bomb;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MAGMA_CREAM;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel sl) {
            Vec3 wind = CataclysmMod.getDirector().getWindEngine().sampleWindMs(getX(), getY(), getZ());
            setDeltaMovement(getDeltaMovement().add(wind.x * 0.0012, -0.015, wind.z * 0.0012));
            sl.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 2, 0.15, 0.15, 0.15, 0.02);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 2, 0.2, 0.2, 0.2, 0.03);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 hit = result.getLocation();
            ExplosionShockwaveEngine.detonate(
                    sl, hit, 3.8, 0.35, true,
                    CataclysmMod.getDirector().getStructuralEngine(),
                    CataclysmMod.getDirector().getWindEngine()
            );
            sl.setBlock(blockPosition(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y, hit.z, 1, 0, 0, 0, 0);
            this.discard();
        }
    }
}
