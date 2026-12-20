package com.smartanimals.mixin;

import com.smartanimals.ai.EndermanPearlTeleportManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ThrownEnderpearl.class)
public abstract class EndermanPearlInterceptionMixin {

    private static final double INTERCEPT_RADIUS = 32.0;
    private static final float INTERCEPT_CHANCE = 0.20F;

    @Inject(method = "onHit", at = @At("HEAD"))
    private void smartAnimals$endermanPearlInterception(HitResult hitResult, CallbackInfo ci) {
        ThrownEnderpearl pearl = (ThrownEnderpearl) (Object) this;
        if (pearl.level().isClientSide()) {
            return;
        }
        if (!(pearl.getOwner() instanceof Player thrower)) {
            return;
        }
        Vec3 landing = hitResult.getLocation();
        List<Enderman> candidates = pearl.level().getEntitiesOfClass(
                Enderman.class,
                thrower.getBoundingBox().inflate(INTERCEPT_RADIUS),
                e -> e.isAlive()
                        && !e.isRemoved()
                        && !e.isPassenger()
                        && e.getTarget() == thrower);
        for (Enderman enderman : candidates) {
            if (enderman.getRandom().nextFloat() < INTERCEPT_CHANCE) {
                if (thrower instanceof ServerPlayer serverPlayer) {
                    EndermanPearlTeleportManager.start(enderman, serverPlayer, landing);
                    continue;
                }
                enderman.teleport(landing.x, landing.y, landing.z);
            }
        }
    }
}
