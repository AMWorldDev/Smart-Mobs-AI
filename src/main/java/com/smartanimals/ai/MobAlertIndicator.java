package com.smartanimals.ai;

import com.smartanimals.network.MobAlertS2C;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

public final class MobAlertIndicator {

    private MobAlertIndicator() {
    }

    private static final boolean ENABLED = true;

    private static final long COOLDOWN_TICKS = 1200L;

    private static final double SHOUT_DISTANCE = 2.5D;

    private static final Map<LivingEntity, Long> LAST_SHOWN = new WeakHashMap<>();

    public static void register() {
        MobAlertS2C.register();
    }

    public static void trigger(LivingEntity mob, LivingEntity threat) {
        if (!ENABLED || mob == null) {
            return;
        }
        if (mob.level().isClientSide()) {
            return;
        }
        if (mob.isRemoved() || !mob.isAlive()) {
            return;
        }

        long now = mob.level().getGameTime();
        Long last = LAST_SHOWN.get(mob);
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }

        LAST_SHOWN.put(mob, now);

        boolean pointBlank = threat != null
                && mob.distanceToSqr(threat) <= SHOUT_DISTANCE * SHOUT_DISTANCE;

        boolean marks = com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.MOB_ALERT);
        if (marks) {
            MobAlertS2C.sendToTracking(mob, pointBlank ? 1 : 0);
        }

        if (threat instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.smartanimals.util.GameplayTips.fireWeapon(
                    serverPlayer, "tip.smartmobs.panic",
                    WeaponPanicUtil.getThreatItem(serverPlayer));
            if (marks) {
                com.smartanimals.util.GameplayTips.fire(
                        serverPlayer, "tip.smartmobs.indicator", "");
            }
        }
    }
}
