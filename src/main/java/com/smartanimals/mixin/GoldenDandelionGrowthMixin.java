package com.smartanimals.mixin;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AgeableMob.class)
public abstract class GoldenDandelionGrowthMixin {

    @Shadow
    protected int ageLockParticleTimer;

    @Shadow
    protected abstract void setAgeLocked(boolean locked);

    @Unique
    private static final String smartAnimals$GROWTH_MULTIPLIER_KEY = "SmartAnimalsGoldenGrowth";

    @Unique
    private static final String smartAnimals$GROWTH_REMAINDER_KEY = "SmartAnimalsGoldenGrowthRemainder";

    @Unique
    private float smartAnimals$growthMultiplier = 1.0F;

    @Unique
    private float smartAnimals$growthRemainder;

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$tryGrowthBoost(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        AgeableMob mob = (AgeableMob) (Object) this;
        if (mob.level().isClientSide()) {
            return;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!AgeableMob.canUseGoldenDandelion(stack, mob.isBaby(), ageLockParticleTimer, mob)
                || mob.getRandom().nextFloat() >= 0.07F) {
            return;
        }

        setAgeLocked(false);
        mob.setPersistenceRequired();
        smartAnimals$growthMultiplier = 1.5F + mob.getRandom().nextFloat() * 1.5F;
        smartAnimals$growthRemainder = 0.0F;
        stack.consume(1, player);
        mob.level().playSound(
                null,
                mob.blockPosition(),
                SoundEvents.GOLDEN_DANDELION_USE,
                SoundSource.PLAYERS
        );
        if (mob.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.HEART,
                    mob.getX(),
                    mob.getY() + mob.getBbHeight() * 0.5,
                    mob.getZ(),
                    8,
                    0.3,
                    0.3,
                    0.3,
                    0.0
            );
        }
        cir.setReturnValue(InteractionResult.SUCCESS);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void smartAnimals$applyGrowthBoost(CallbackInfo ci) {
        AgeableMob mob = (AgeableMob) (Object) this;
        if (mob.level().isClientSide() || !mob.isAlive()) {
            return;
        }
        if (!mob.isBaby()) {
            smartAnimals$growthMultiplier = 1.0F;
            smartAnimals$growthRemainder = 0.0F;
            return;
        }
        if (!mob.canAgeUp() || smartAnimals$growthMultiplier <= 1.0F) {
            return;
        }

        float growth = smartAnimals$growthRemainder + smartAnimals$growthMultiplier - 1.0F;
        int extraAgeTicks = (int) growth;
        smartAnimals$growthRemainder = growth - extraAgeTicks;
        if (extraAgeTicks > 0) {
            mob.setAge(Math.min(0, mob.getAge() + extraAgeTicks));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$saveGrowthBoost(ValueOutput output, CallbackInfo ci) {
        if (smartAnimals$growthMultiplier > 1.0F) {
            output.putFloat(smartAnimals$GROWTH_MULTIPLIER_KEY, smartAnimals$growthMultiplier);
            output.putFloat(smartAnimals$GROWTH_REMAINDER_KEY, smartAnimals$growthRemainder);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$loadGrowthBoost(ValueInput input, CallbackInfo ci) {
        float multiplier = input.getFloatOr(smartAnimals$GROWTH_MULTIPLIER_KEY, 1.0F);
        if (!Float.isFinite(multiplier) || multiplier < 1.5F || multiplier > 3.0F) {
            multiplier = 1.0F;
        }
        smartAnimals$growthMultiplier = multiplier;
        smartAnimals$growthRemainder =
                multiplier > 1.0F
                        ? Math.max(0.0F, Math.min(1.0F,
                                input.getFloatOr(smartAnimals$GROWTH_REMAINDER_KEY, 0.0F)))
                        : 0.0F;
    }
}
