package com.smartanimals.mixin;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.util.GameplayTips;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class SpiderPoisonBiteMixin {

    @Inject(
            method = "hurtServer",
            at = @At("RETURN")
    )
    private void smartAnimals$spiderPoisonBite(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {

        if (!cir.getReturnValue()) {
            return;
        }

        Entity attacker = source.getEntity();

        if (!(attacker instanceof Spider spider)) {
            return;
        }

        if (!Mechanics.enabled(Mechanic.SPIDER_POISON)) {
            return;
        }

        if (spider.getRandom().nextFloat() >= 0.03F) {
            return;
        }

        Player player =
                (Player) (Object) this;

        if (player instanceof ServerPlayer serverPlayer) {
            Mechanics.threat(serverPlayer, spider, Mechanic.SPIDER_POISON);
            Mechanics.witness(spider, Mechanic.SPIDER_POISON);
            GameplayTips.fire(serverPlayer, "tip.smartmobs.spider_poison", spider);
        }

        player.addEffect(
                new MobEffectInstance(
                        MobEffects.POISON,
                        80,
                        0
                )
        );
    }
}

