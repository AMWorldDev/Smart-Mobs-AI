package com.smartanimals.client.mixin;

import com.smartanimals.client.animation.ZombieAxeAnimator;
import com.smartanimals.client.animation.ZombieSwordSweepAnimator;
import com.smartanimals.client.render.ZombieAxeAttackRenderState;
import com.smartanimals.client.render.ZombieSwordSweepRenderState;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.world.InteractionHand;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class ZombieAxeAttackModelMixin {

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void smartAnimals$playAxeJumpAttack(
            HumanoidRenderState state,
            CallbackInfo ci) {
        if (!((Object) this instanceof ZombieModel<?> model)
                || !(state instanceof ZombieRenderState)) {
            return;
        }

        ZombieAxeAttackRenderState attack = (ZombieAxeAttackRenderState) state;
        ZombieSwordSweepRenderState sweep = (ZombieSwordSweepRenderState) state;

        if (state.isUsingItem && state.useItemHand == InteractionHand.OFF_HAND) {
            this.smartAnimals$applyShieldBlockPose(model);
        }

        ZombieAxeAnimator.apply(
                model,
                attack.smartAnimals$axeAttackVariant(),
                attack.smartAnimals$axeAttackAgeTicks()
        );
        ZombieSwordSweepAnimator.apply(
                model,
                sweep.smartAnimals$swordSweepVariant(),
                sweep.smartAnimals$swordSweepAgeTicks()
        );
    }

    @Unique
    private void smartAnimals$applyShieldBlockPose(ZombieModel<?> model) {
        net.minecraft.client.model.geom.ModelPart arm = model.leftArm;
        arm.xRot = arm.xRot * 0.5F - 0.9424779F
                + this.smartAnimals$clamp(model.head.xRot, -1.3962634F, 0.4363323F);
        arm.yRot = -30.0F * 0.017453292F
                + this.smartAnimals$clamp(model.head.yRot, -0.5235988F, 0.5235988F);
    }

    @Unique
    private float smartAnimals$clamp(float value, float min, float max) {
        return Math.min(max, Math.max(min, value));
    }
}
