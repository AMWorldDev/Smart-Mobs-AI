package com.smartanimals.mixin;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageSource;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class BreezeReflectMixin {

    @Inject(
            method = "hurtServer",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$reflect(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        LivingEntity victim = (LivingEntity) (Object) this;

        if (!(victim instanceof Breeze breeze)) {
            return;
        }

        if (BreezeState.isDecoy(breeze)) {
            if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker) {
                com.smartanimals.util.GameplayTips.fire(
                        attacker, "tip.smartmobs.breeze_clone", "minecraft:breeze");
            }
            level.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.POOF,
                    breeze.getX(),
                    breeze.getEyeY(),
                    breeze.getZ(),
                    10,
                    0.3D,
                    0.4D,
                    0.3D,
                    0.02D
            );
            breeze.discard();
            cir.setReturnValue(false);
            cir.cancel();
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.BREEZE_DEFLECT)) {
            return;
        }

        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();

        if (!(attacker instanceof LivingEntity attackerLiving) || direct != attacker) {
            return;
        }

        if (breeze.getRandom().nextFloat() >= BreezeConfig.BREEZE_REFLECT_CHANCE) {
            return;
        }

        cir.setReturnValue(false);
        cir.cancel();

        Vec3 dir = attackerLiving.position().subtract(breeze.position());
        double len = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        if (len > 1.0E-4D) {
            double nx = dir.x / len;
            double nz = dir.z / len;
            attackerLiving.push(
                    nx * BreezeConfig.BREEZE_REFLECT_KNOCKBACK,
                    BreezeConfig.BREEZE_REFLECT_UPWARD,
                    nz * BreezeConfig.BREEZE_REFLECT_KNOCKBACK
            );
        }

        if (attackerLiving instanceof Player attackerPlayer) {
            MessageHelper.sendActionBarIfEnabled(
                    attackerPlayer,
                    Component.translatable("message.smartmobs.breeze_reflected"),
                    "minecraft:breeze",
                    MessageSource.MOB
            );
            if (attackerPlayer instanceof net.minecraft.server.level.ServerPlayer serverAttacker) {
                com.smartanimals.util.GameplayTips.fire(
                        serverAttacker, "tip.smartmobs.breeze_deflect", "minecraft:breeze");
            }
        }
    }
}
