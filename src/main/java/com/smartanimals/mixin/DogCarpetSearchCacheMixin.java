package com.smartanimals.mixin;

import com.smartanimals.ai.DogCarpetSearchCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class DogCarpetSearchCacheMixin {

    @Inject(
            method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("RETURN")
    )
    private void smartAnimals$invalidateDogCarpetSearch(
            net.minecraft.core.BlockPos pos,
            BlockState newState,
            int flags,
            CallbackInfoReturnable<BlockState> cir
    ) {
        if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
            DogCarpetSearchCache.onBlockStateChanged(level, cir.getReturnValue(), newState);
        }
    }
}
