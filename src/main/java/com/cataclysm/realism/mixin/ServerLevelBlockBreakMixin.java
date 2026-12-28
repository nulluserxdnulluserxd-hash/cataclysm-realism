package com.cataclysm.realism.mixin;

import com.cataclysm.realism.CataclysmMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks player/entity block destruction into the budgeted BFS structural integrity solver
 * so mining the bottom of an overhang or bridge triggers realistic collapse cascades.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelBlockBreakMixin {
    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void cataclysm$onDestroyBlock(BlockPos pos, boolean dropBlock, Entity entity, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            CataclysmMod.getDirector().getStructuralEngine().enqueueNeighbors(pos);
            CataclysmMod.getDirector().getGranularEngine().enqueue(pos.above());
        }
    }
}
