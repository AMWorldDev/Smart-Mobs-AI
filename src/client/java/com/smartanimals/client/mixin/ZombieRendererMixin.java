package com.smartanimals.client.mixin;

import com.smartanimals.client.render.ZombieAxeAttackRenderState;
import com.smartanimals.client.render.ZombieSwordSweepRenderState;
import com.smartanimals.entity.ZombieAxeJumpAttackState;
import com.smartanimals.entity.ZombieSwordSweepState;

import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractZombieRenderer.class)
public class ZombieRendererMixin {

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/monster/zombie/Zombie;"
                    + "Lnet/minecraft/client/renderer/entity/state/ZombieRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractAxeAttack(
            Zombie zombie,
            ZombieRenderState state,
            float partialTick,
            CallbackInfo ci) {
        boolean isZombie = zombie.getType() == EntityTypes.ZOMBIE;
        int age = isZombie ? ZombieAxeJumpAttackState.getAge(zombie) : -1;
        int variant = isZombie ? ZombieAxeJumpAttackState.getVariant(zombie) : -1;

        ((ZombieAxeAttackRenderState) state).smartAnimals$setAxeAttackAgeTicks(
                age < 0 ? -1.0F : age + partialTick
        );
        ((ZombieAxeAttackRenderState) state).smartAnimals$setAxeAttackVariant(variant);

        int sweepAge = isZombie ? ZombieSwordSweepState.getAge(zombie) : -1;
        int sweepVariant = isZombie ? ZombieSwordSweepState.getVariant(zombie) : -1;

        ((ZombieSwordSweepRenderState) state).smartAnimals$setSwordSweepAgeTicks(
                sweepAge < 0 ? -1.0F : sweepAge + partialTick
        );
        ((ZombieSwordSweepRenderState) state).smartAnimals$setSwordSweepVariant(sweepVariant);

    }
}
