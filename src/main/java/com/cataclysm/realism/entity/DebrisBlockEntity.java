package com.cataclysm.realism.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Factory for tornado / blast / collapse debris.
 * Uses vanilla FallingBlockEntity — no custom EntityType or subclassing (26.x safe).
 * FallingBlockEntity.fall() already adds the entity to the world.
 */
public final class DebrisBlockEntity {
    private DebrisBlockEntity() {}

    /**
     * Spawn a falling debris block at (x,y,z) with the given state and initial velocity.
     * Caller must NOT call addFreshEntity — fall() already registers the entity.
     * If the block at the position was already cleared, this temporarily places state then falls it.
     */
    public static FallingBlockEntity create(ServerLevel level, double x, double y, double z,
                                            BlockState state, Vec3 initialVelocity) {
        BlockState s = (state != null && !state.isAir()) ? state : Blocks.COBBLESTONE.defaultBlockState();
        BlockPos pos = BlockPos.containing(x, y, z);

        // fall() requires the block to exist at pos, then converts it to an entity and clears the cell
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, s, 3);
        }

        FallingBlockEntity entity = FallingBlockEntity.fall(level, pos, s);
        entity.setPos(x, y, z);
        entity.setDeltaMovement(initialVelocity);
        entity.time = 1;
        entity.dropItem = true;
        return entity;
    }

    /** Convenience: spawn and do not return (callers that used to addFreshEntity). */
    public static void spawn(ServerLevel level, double x, double y, double z,
                             BlockState state, Vec3 initialVelocity) {
        create(level, x, y, z, state, initialVelocity);
    }
}
