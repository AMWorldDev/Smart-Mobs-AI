package com.smartanimals.mixin;

import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.GameplayTips;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(Warden.class)
public abstract class WardenEntityMixin {

    @Unique
    private static final int SMART_ANIMALS_HITS_REQUIRED = 5;

    @Unique
    private static final long SMART_ANIMALS_RAGE_TICKS = 20L * 60L;

    @Unique
    private static final int SMART_ANIMALS_RAGE_REFRESH_TICKS = 200;

    @Unique
    private static final int SMART_ANIMALS_RAGE_SNIFF_HOLD_TICKS = 96;

    @Unique
    private static final int SMART_ANIMALS_RAGE_SNIFF_COOLDOWN_TICKS = 220;

    @Unique
    private static final Map<Player, Long>
            SMART_ANIMALS_LAST_MESSAGE =
            new WeakHashMap<>();

    @Unique
    private static final long
            SMART_ANIMALS_MESSAGE_COOLDOWN =
            40L;

    @Unique
    private int smartAnimals$hitCount = 0;

    @Unique
    private long smartAnimals$rageEndGameTime = -1L;

    @Unique
    private long smartAnimals$lastRageRefreshGameTime = -1L;

    @Unique
    private Entity smartAnimals$rageTarget;

    @Unique
    private java.util.UUID smartAnimals$rageTargetUUID;

    @Unique
    private long smartAnimals$sniffPoseUntilGameTime = -1L;

    @Unique
    private long smartAnimals$nextSniffGameTime = -1L;

    @Unique
    private boolean smartAnimals$sniffSpeedFrozen = false;

    @Unique
    private double smartAnimals$sniffSpeedBase = 0.0D;

    @Inject(
            method = "hurtServer",
            at = @At("HEAD")
    )
    private void smartAnimals$countPlayerHits(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {

        Warden warden =
                (Warden) (Object) this;

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.WARDEN_RAGE)) {
            return;
        }

        if (warden.level().getGameTime() < smartAnimals$rageEndGameTime) {
            smartAnimals$showWrathMessage(source, true);
            return;
        }

        if (!(source.getEntity() instanceof Player player)
                || source.getEntity() == warden) {
            return;
        }

        smartAnimals$hitCount++;

        if (smartAnimals$hitCount == 1) {
            GameplayTips.fire(player, "tip.smartmobs.warden_rage", warden);
        }

        smartAnimals$showWrathMessage(source, false);

        if (smartAnimals$hitCount >= SMART_ANIMALS_HITS_REQUIRED) {
            smartAnimals$hitCount = 0;
            smartAnimals$rageEndGameTime =
                    warden.level().getGameTime()
                            + SMART_ANIMALS_RAGE_TICKS;
            smartAnimals$rageTarget = player;
            smartAnimals$lastRageRefreshGameTime =
                    warden.level().getGameTime();

            com.smartanimals.mechanics.Mechanics.witness(
                    warden,
                    com.smartanimals.mechanics.Mechanic.WARDEN_RAGE);

            smartAnimals$showEnragedMessage(player);
        }
    }

    @Unique
    private void smartAnimals$showWrathMessage(
            DamageSource source,
            boolean enraged
    ) {

        Warden warden =
                (Warden) (Object) this;

        if (warden.level().isClientSide()) {
            return;
        }

        if (!(source.getEntity()
                instanceof Player player)) {
            return;
        }

        long currentTime =
                warden.level().getGameTime();

        long lastMessage =
                SMART_ANIMALS_LAST_MESSAGE
                        .getOrDefault(
                                player,
                                -100L
                        );

        if (currentTime - lastMessage
                < SMART_ANIMALS_MESSAGE_COOLDOWN) {
            return;
        }

        MessageHelper.sendActionBarIfEnabled(
                player,
                enraged
                        ? Component.translatable(
                                "message.smartmobs.warden_enraged")
                        : Component.translatable(
                                "message.smartmobs.warden_wrath",
                                smartAnimals$hitCount,
                                SMART_ANIMALS_HITS_REQUIRED),
                "minecraft:warden",
                com.smartanimals.util.MessageSource.SYSTEM
        );

        SMART_ANIMALS_LAST_MESSAGE.put(
                player,
                currentTime
        );
    }

    @Unique
    private void smartAnimals$showEnragedMessage(Player player) {
        MessageHelper.sendActionBarIfEnabled(
                player,
                Component.translatable("message.smartmobs.warden_enraged"),
                "minecraft:warden",
                com.smartanimals.util.MessageSource.SYSTEM
        );
    }

    @Inject(
            method = "addAdditionalSaveData",
            at = @At("HEAD")
    )
    private void smartAnimals$saveRageState(
            net.minecraft.world.level.storage.ValueOutput output,
            CallbackInfo ci
    ) {
        Warden warden = (Warden) (Object) this;
        smartAnimals$unfreezeSniffSpeed(warden);
        output.putInt("smartanimals_rage_hits", smartAnimals$hitCount);
        output.putLong("smartanimals_rage_end", smartAnimals$rageEndGameTime);
        output.putLong(
                "smartanimals_rage_refresh",
                smartAnimals$lastRageRefreshGameTime);
        output.putLong(
                "smartanimals_rage_sniff_until",
                smartAnimals$sniffPoseUntilGameTime);
        output.putLong(
                "smartanimals_rage_next_sniff",
                smartAnimals$nextSniffGameTime);
        if (smartAnimals$rageTarget != null) {
            output.putString(
                    "smartanimals_rage_target",
                    smartAnimals$rageTarget.getUUID().toString());
        }
    }

    @Inject(
            method = "readAdditionalSaveData",
            at = @At("RETURN")
    )
    private void smartAnimals$loadRageState(
            net.minecraft.world.level.storage.ValueInput input,
            CallbackInfo ci
    ) {
        Warden warden = (Warden) (Object) this;
        var speed = warden.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getBaseValue() <= 0.0D) {
            speed.setBaseValue(0.30000001192092896D);
        }
        smartAnimals$hitCount =
                input.getIntOr("smartanimals_rage_hits", 0);
        smartAnimals$rageEndGameTime =
                input.getLongOr("smartanimals_rage_end", -1L);
        smartAnimals$lastRageRefreshGameTime =
                input.getLongOr("smartanimals_rage_refresh", -1L);
        smartAnimals$sniffPoseUntilGameTime =
                input.getLongOr("smartanimals_rage_sniff_until", -1L);
        smartAnimals$nextSniffGameTime =
                input.getLongOr("smartanimals_rage_next_sniff", -1L);
        smartAnimals$rageTargetUUID = input
                .getString("smartanimals_rage_target")
                .map(java.util.UUID::fromString)
                .orElse(null);
    }

    @Inject(
            method = "tick",
            at = @At("HEAD")
    )
    private void smartAnimals$rageTick(
            CallbackInfo ci
    ) {

        Warden warden =
                (Warden) (Object) this;

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.WARDEN_RAGE)) {
            smartAnimals$rageEndGameTime = -1L;
            smartAnimals$rageTarget = null;
            smartAnimals$rageTargetUUID = null;
            smartAnimals$hitCount = 0;
            smartAnimals$releaseRageSniffPose(warden);
            return;
        }

        long now = warden.level().getGameTime();

        if (now >= smartAnimals$rageEndGameTime) {
            if (smartAnimals$rageEndGameTime > 0) {
                smartAnimals$hitCount = 0;
                smartAnimals$rageTarget = null;
                smartAnimals$rageTargetUUID = null;
                smartAnimals$releaseRageSniffPose(warden);
            } else if (warden.hasPose(Pose.SNIFFING)) {

                smartAnimals$releaseRageSniffPose(warden);
            }
            smartAnimals$rageEndGameTime = -1L;
            return;
        }

        smartAnimals$rageSniffPose(warden, now);

        if (now - smartAnimals$lastRageRefreshGameTime
                < SMART_ANIMALS_RAGE_REFRESH_TICKS) {
            return;
        }
        smartAnimals$lastRageRefreshGameTime = now;

        Entity target = smartAnimals$validRageTarget(warden);
        if (target != null) {
            warden.increaseAngerAt(target);
        }

    }

    @Unique
    private void smartAnimals$rageSniffPose(Warden warden, long now) {

        boolean vanillaSniffing = warden.getBrain()
                .hasMemoryValue(MemoryModuleType.IS_SNIFFING);

        if (vanillaSniffing) {
            smartAnimals$unfreezeSniffSpeed(warden);
        }

        if (warden.hasPose(Pose.SNIFFING)) {
            if (!vanillaSniffing && now < smartAnimals$sniffPoseUntilGameTime) {

                if (warden.getTarget() != null) {
                    warden.setPose(Pose.STANDING);
                    smartAnimals$unfreezeSniffSpeed(warden);
                    smartAnimals$sniffPoseUntilGameTime = -1L;
                    smartAnimals$nextSniffGameTime =
                            now + SMART_ANIMALS_RAGE_SNIFF_COOLDOWN_TICKS;
                    return;
                }

                smartAnimals$freezeSniffSpeed(warden);
                warden.getNavigation().stop();
            } else if (!vanillaSniffing && now >= smartAnimals$sniffPoseUntilGameTime) {
                warden.setPose(Pose.STANDING);
                smartAnimals$unfreezeSniffSpeed(warden);
                smartAnimals$sniffPoseUntilGameTime = -1L;

                smartAnimals$nextSniffGameTime =
                        now + SMART_ANIMALS_RAGE_SNIFF_COOLDOWN_TICKS;
            }
            return;
        }

        if (now < smartAnimals$sniffPoseUntilGameTime) {
            smartAnimals$sniffPoseUntilGameTime = -1L;
            smartAnimals$nextSniffGameTime =
                    now + SMART_ANIMALS_RAGE_SNIFF_COOLDOWN_TICKS;
            smartAnimals$unfreezeSniffSpeed(warden);
            return;
        }

        if (vanillaSniffing
                || !warden.hasPose(Pose.STANDING)
                || now < smartAnimals$nextSniffGameTime) {
            return;
        }

        if (warden.getTarget() != null) {
            return;
        }

        warden.setPose(Pose.SNIFFING);
        smartAnimals$sniffPoseUntilGameTime =
                now + SMART_ANIMALS_RAGE_SNIFF_HOLD_TICKS;

    }

    @Unique
    private void smartAnimals$freezeSniffSpeed(Warden warden) {
        if (smartAnimals$sniffSpeedFrozen) {
            return;
        }
        var speed = warden.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        smartAnimals$sniffSpeedBase = speed.getBaseValue();
        speed.setBaseValue(0.0D);
        smartAnimals$sniffSpeedFrozen = true;
    }

    @Unique
    private void smartAnimals$unfreezeSniffSpeed(Warden warden) {
        if (!smartAnimals$sniffSpeedFrozen) {
            return;
        }
        smartAnimals$sniffSpeedFrozen = false;
        var speed = warden.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(smartAnimals$sniffSpeedBase);
        }
    }

    @Unique
    private void smartAnimals$releaseRageSniffPose(Warden warden) {
        smartAnimals$unfreezeSniffSpeed(warden);

        boolean vanillaSniffing = warden.getBrain()
                .hasMemoryValue(MemoryModuleType.IS_SNIFFING);
        if (!vanillaSniffing && warden.hasPose(Pose.SNIFFING)) {
            warden.setPose(Pose.STANDING);
        }
        smartAnimals$sniffPoseUntilGameTime = -1L;
        smartAnimals$nextSniffGameTime = -1L;
    }

    @Unique
    private Entity smartAnimals$validRageTarget(Warden warden) {

        if (smartAnimals$rageTarget == null
                && smartAnimals$rageTargetUUID != null
                && warden.level() instanceof ServerLevel serverLevel) {
            Entity resolved =
                    serverLevel.getEntity(smartAnimals$rageTargetUUID);
            if (resolved != null) {
                smartAnimals$rageTarget = resolved;
            }
        }
        Entity target = smartAnimals$rageTarget;
        if (target != null
                && target.isAlive()
                && target.level() == warden.level()
                && warden.canTargetEntity(target)) {
            return target;
        }

        LivingEntity current = warden.getTarget();
        if (current instanceof Player
                && current.isAlive()
                && current.level() == warden.level()) {
            return current;
        }

        return null;
    }
}
