package com.smartanimals.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ElytraBreakFallMixin {

    private static final int BREAK_TICKS = 20;

    private static final int SINK_TICKS = 10;

    private static final double SINK_V = -0.12D;

    private static final double DROP_V = -0.55D;

    @Unique
    private boolean smartAnimals$wasFallFlying;

    @Unique
    private int smartAnimals$breakTicks = -1;

    @Unique
    private boolean smartAnimals$armed;

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$elytraBreakFall(Vec3 travelVector, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player player) || !player.isLocalPlayer()) {
            return;
        }

        boolean flying = self.isFallFlying();
        if (flying && chestNearlyBroken(player)) {
            smartAnimals$armed = true;
        }
        if (self.onGround() || self.isInWater()) {
            smartAnimals$armed = false;
        }
        if (smartAnimals$wasFallFlying
                && !flying
                && !self.onGround()
                && !self.isInWater()
                && self.getDeltaMovement().y < -0.05D
                && smartAnimals$armed) {
            smartAnimals$breakTicks = 0;
            smartAnimals$armed = false;
        }
        smartAnimals$wasFallFlying = flying;

        if (smartAnimals$breakTicks < 0) {
            return;
        }
        if (self.onGround() || self.isInWater() || flying
                || self.isPassenger() || self.isDeadOrDying()) {
            smartAnimals$breakTicks = -1;
            return;
        }
        if (smartAnimals$breakTicks >= BREAK_TICKS) {

            smartAnimals$breakTicks = -1;
            return;
        }

        smartAnimals$breakTicks++;
        Vec3 v = self.getDeltaMovement();
        double vy = smartAnimals$breakTicks <= SINK_TICKS ? SINK_V : DROP_V;
        double damp = smartAnimals$breakTicks <= SINK_TICKS ? 0.6D : 0.2D;
        Vec3 velocity = new Vec3(v.x * damp, vy, v.z * damp);
        self.setDeltaMovement(velocity);
        self.move(MoverType.SELF, velocity);
        ci.cancel();
    }

    @Unique
    private static boolean chestNearlyBroken(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.isDamageableItem()
                && chest.getDamageValue() >= chest.getMaxDamage() - 1;
    }
}
