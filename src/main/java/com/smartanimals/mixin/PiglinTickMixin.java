package com.smartanimals.mixin;

import com.smartanimals.advancement.FriendOfShadows;
import com.smartanimals.ai.PiglinSilentBlade;
import com.smartanimals.ai.PiglinTrading;
import com.smartanimals.entity.PiglinBarterAnimationState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Piglin.class)
public class PiglinTickMixin {

    @Inject(
            method = "customServerAiStep",
            at = @At("TAIL")
    )
    private void smartAnimals$tradingTick(
            ServerLevel level,
            CallbackInfo ci
    ) {

        Piglin piglin =
                (Piglin) (Object) this;

        PiglinBarterAnimationState.tick(piglin);

        PiglinTrading.tickRestock(piglin);

        boolean darkCityWarrior = PiglinSilentBlade.isDarkCityPiglin(piglin);
        boolean trading = PiglinTrading.isTrading(piglin);

        if (trading) {

            PiglinTrading.tick(
                    piglin
            );

            return;
        }

        if (piglin.tickCount % PiglinSilentBlade.WARRIOR_AGGRO_INTERVAL_TICKS == 0
                && darkCityWarrior) {
            if (piglin.getTarget() instanceof ServerPlayer targetPlayer
                    && FriendOfShadows.isAdvancementDone(targetPlayer)) {
                PiglinSilentBlade.clearWarriorTarget(piglin);
                piglin.setTarget(null);
            } else if (PiglinSilentBlade.holdsSilentBlade(piglin)) {
                LivingEntity target = PiglinSilentBlade.findWarriorTarget(piglin);
                if (target != null) {
                    PiglinSilentBlade.setWarriorTarget(piglin, target);
                } else if (piglin.getTarget() instanceof Player) {
                    PiglinSilentBlade.clearWarriorTarget(piglin);
                }
            }
        }
    }
}

