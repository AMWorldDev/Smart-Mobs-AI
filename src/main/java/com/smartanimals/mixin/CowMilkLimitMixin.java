package com.smartanimals.mixin;

import com.smartanimals.util.CowMilkData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractCow.class)
public abstract class CowMilkLimitMixin {

    @Unique
    private boolean smartanimals$milkHeldBucket;

    @Inject(
            method = "mobInteract",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartanimals$captureHeld(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {

        if (!(((Object) this) instanceof Cow)) return;

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.COW_MILK_LIMIT)) {
            return;
        }

        this.smartanimals$milkHeldBucket =
                player.getItemInHand(hand).getItem() == Items.BUCKET;

        if (player.level().isClientSide() && this.smartanimals$milkHeldBucket) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(
            method = "mobInteract",
            at = @At("RETURN")
    )
    private void smartanimals$countMilk(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {

        if (!(((Object) this) instanceof Cow)) return;

        if (player.level().isClientSide()) {
            return;
        }

        if (!this.smartanimals$milkHeldBucket) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.COW_MILK_LIMIT)) {
            return;
        }

        if (!cir.getReturnValue().consumesAction()) {
            return;
        }

        ServerLevel serverLevel =
                (ServerLevel) player.level();

        CowMilkData.get(serverLevel)
                .addMilk(
                        ((Cow)(Object)this).getUUID(),
                        CowMilkData.gameTime(serverLevel)
                );
    }
}

