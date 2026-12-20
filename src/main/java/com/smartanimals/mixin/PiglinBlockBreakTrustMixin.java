package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinTrust;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class PiglinBlockBreakTrustMixin {

    @Inject(
            method = "playerWillDestroy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;angerNearbyPiglins(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Z)V",
                    shift = At.Shift.AFTER
            )
    )
    private void smartAnimals$recordGoldBlockBreakTrustPenalty(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player,
            CallbackInfoReturnable<BlockState> cir
    ) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (state.is(Blocks.NETHER_GOLD_ORE)) {
                PiglinTrust.recordNetherGoldOreAggression(serverPlayer, serverLevel);
            } else if (state.is(Blocks.GOLD_BLOCK)) {
                PiglinTrust.recordGoldBlockBreak(serverPlayer, serverLevel);
            }
        }
    }
}
