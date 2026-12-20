package com.smartanimals.mixin;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class PillagerRetargetMixin {

    private static final int CHECK_INTERVAL_TICKS = 20;

    private static final int UNAVAILABLE_TICKS = 120;

    private static final double UNAVAILABLE_DISTANCE_SQR = 32.0D * 32.0D;

    private static final double SEARCH_RADIUS = 24.0D;

    private static final int SWITCH_COOLDOWN_CHECKS = 5;

    @Unique
    private int smartAnimals$unavailableTicks;

    @Unique
    private int smartAnimals$switchCooldown;

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$retargetTick(CallbackInfo ci) {

        if (!((Object) this instanceof Pillager)) {
            return;
        }
        Pillager pillager = (Pillager) (Object) this;
        if (pillager.level().isClientSide()
                || pillager.tickCount % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        if (!Mechanics.enabled(Mechanic.PILLAGER_RETARGET)) {
            smartAnimals$unavailableTicks = 0;
            return;
        }

        LivingEntity target = pillager.getTarget();
        if (!(target instanceof Player player) || !player.isAlive()) {
            smartAnimals$unavailableTicks = 0;
            return;
        }

        if (smartAnimals$switchCooldown > 0) {
            --smartAnimals$switchCooldown;
        }

        boolean unavailable =
                pillager.distanceToSqr(player) > UNAVAILABLE_DISTANCE_SQR
                || !pillager.getSensing().hasLineOfSight(player);

        if (unavailable) {
            smartAnimals$unavailableTicks += CHECK_INTERVAL_TICKS;
        } else {
            smartAnimals$unavailableTicks = 0;
        }

        if (smartAnimals$unavailableTicks < UNAVAILABLE_TICKS
                || smartAnimals$switchCooldown > 0) {
            return;
        }

        Player next = findReplacement(pillager, player);
        smartAnimals$unavailableTicks = 0;
        if (next == null) {

            smartAnimals$switchCooldown = SWITCH_COOLDOWN_CHECKS;
            return;
        }

        pillager.setTarget(next);
        smartAnimals$switchCooldown = SWITCH_COOLDOWN_CHECKS;
        Mechanics.witness(pillager, Mechanic.PILLAGER_RETARGET);
    }

    private static Player findReplacement(Pillager pillager, Player current) {

        if (!(pillager.level() instanceof ServerLevel level)) {
            return null;
        }
        AABB box = pillager.getBoundingBox().inflate(SEARCH_RADIUS);
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player candidate : level.players()) {
            if (candidate == current
                    || !candidate.isAlive()
                    || candidate.isSpectator()
                    || candidate.isCreative()
                    || !box.intersects(candidate.getBoundingBox())) {
                continue;
            }
            double distance = pillager.distanceToSqr(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }
}
