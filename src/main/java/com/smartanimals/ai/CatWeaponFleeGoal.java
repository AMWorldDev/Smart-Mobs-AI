package com.smartanimals.ai;

import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageCause;
import com.smartanimals.util.MessageSource;
import com.smartanimals.config.PanicConfig;
import com.smartanimals.config.PanicOptimizationConfig;
import com.smartanimals.ai.panic.PanicManager;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;
import java.util.Random;
import java.util.UUID;

public class CatWeaponFleeGoal extends Goal {

    private final Cat cat;
    private final double speed;
    private final EntityQueryBuffer<Player> threateningPlayerQuery =
            new EntityQueryBuffer<>(Player.class);

    private Player threateningPlayer;

    private double targetX;
    private double targetY;
    private double targetZ;

    private int checkCooldown = 0;
    private int threatScanCooldown;
    private Player cachedThreat;

    private static final Random RANDOM = new Random();
    private final boolean fearless;

    private static final double DETECTION_RADIUS = 5.0D;
    private static final float FEARLESS_CHANCE = PanicConfig.FEARLESS_ANIMAL_CHANCE;

    private static final long ALARM_COOLDOWN = 40L;

    private long lastAlarmTime = -100L;

    public CatWeaponFleeGoal(
            Cat cat,
            double speed
    ) {

        this.cat = cat;
        this.speed = speed;
        this.fearless = RANDOM.nextFloat() < FEARLESS_CHANCE;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_WEAPON_FLEE)) {
            return false;
        }

        if (!this.cat.isTame()) {
            return false;
        }

        if (this.fearless) {
            return false;
        }

        if (this.cat.isOrderedToSit()) {
            return false;
        }

        Player nearbyPlayer =
                findThreateningPlayer();

        if (nearbyPlayer == null) {
            return false;
        }

        this.threateningPlayer =
                nearbyPlayer;

        this.checkCooldown = 5;

        alarm();

        chooseEscapeFrom(
                nearbyPlayer.getX(),
                nearbyPlayer.getZ()
        );

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.CAT_WEAPON_FLEE)) {
            return false;
        }

        if (this.cat.isOrderedToSit()) {
            return false;
        }

        if (this.threateningPlayer == null) {
            return false;
        }

        if (!this.threateningPlayer.isAlive()) {
            return false;
        }

        if (this.checkCooldown > 0) {
            this.checkCooldown--;
        }

        if (this.checkCooldown <= 0) {

            this.checkCooldown = 5;

            if (this.threateningPlayer.isSpectator()
                    || threatItem(this.threateningPlayer).isEmpty()) {
                return false;
            }

            if (this.cat.distanceToSqr(
                    this.threateningPlayer
            ) > DETECTION_RADIUS
                    * DETECTION_RADIUS) {

                return false;
            }

            if (isOwner(
                    this.threateningPlayer
            )) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.cat, com.smartanimals.mechanics.Mechanic.CAT_WEAPON_FLEE);

        runAway();
    }

    @Override
    public void tick() {

        if (this.cat.getNavigation().isDone()
                && RANDOM.nextInt(20) == 0) {

            if (this.threateningPlayer != null) {

                chooseEscapeFrom(
                        this.threateningPlayer.getX(),
                        this.threateningPlayer.getZ()
                );
            }

            runAway();
        }
    }

    @Override
    public void stop() {

        this.threateningPlayer = null;

        this.checkCooldown = 0;

        this.cat.getNavigation().stop();
    }

    private Player findThreateningPlayer() {
        if (threatScanCooldown > 0) {
            threatScanCooldown--;
            return isThreatCandidate(cachedThreat) ? cachedThreat : null;
        }

        threatScanCooldown = 0;
        Player nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Player candidate : this.threateningPlayerQuery.find(
                this.cat.level(),
                this.cat.getBoundingBox().inflate(DETECTION_RADIUS),
                this::isThreatCandidate
        )) {
            double distance = this.cat.distanceToSqr(candidate);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }
        cachedThreat = nearest;
        return cachedThreat;
    }

    private boolean isThreatCandidate(Player player) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && !isOwner(player)
                && this.cat.distanceToSqr(player) <= DETECTION_RADIUS * DETECTION_RADIUS
                && !threatItem(player).isEmpty();
    }

    private void chooseEscapeFrom(
            double threatX,
            double threatZ
    ) {

        double dx =
                this.cat.getX() - threatX;

        double dz =
                this.cat.getZ() - threatZ;

        double distance =
                Math.sqrt(
                        dx * dx
                                + dz * dz
                );

        if (distance < 0.001D) {

            double angle =
                    RANDOM.nextDouble()
                            * Math.PI
                            * 2.0D;

            dx = Math.cos(angle);
            dz = Math.sin(angle);

        } else {

            dx /= distance;
            dz /= distance;
        }

        double escapeDistance =
                8.0D
                        + RANDOM.nextDouble()
                        * 4.0D;

        this.targetX =
                this.cat.getX()
                        + dx * escapeDistance;

        this.targetY =
                this.cat.getY() + 1.0D;

        this.targetZ =
                this.cat.getZ()
                        + dz * escapeDistance;
    }

    private void runAway() {

        this.cat.getNavigation().moveTo(
                this.targetX,
                this.targetY,
                this.targetZ,
                this.speed
        );
    }

    private ItemStack threatItem(Player player) {
        if (PanicOptimizationConfig.ENABLED
                && this.cat.level() instanceof ServerLevel serverLevel) {
            return PanicManager.get(serverLevel).threatItem(player);
        }
        return WeaponPanicUtil.getThreatItem(player);
    }

    private boolean isOwner(
            Player player
    ) {

        if (!this.cat.isTame()) {
            return false;
        }

        LivingEntity owner = this.cat.getOwner();

        UUID ownerUUID = owner != null ? owner.getUUID() : null;

        if (ownerUUID == null) {
            return false;
        }

        return ownerUUID.equals(
                player.getUUID()
        );
    }

    private void alarm() {

        long currentTime =
                this.cat.level().getGameTime();

        if (currentTime - lastAlarmTime
                < ALARM_COOLDOWN) {

            return;
        }

        net.minecraft.server.level.ServerPlayer listener =
                this.threateningPlayer instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                        ? serverPlayer
                        : null;
        if (threatItem(this.threateningPlayer).isEmpty()) {
            return;
        }
        boolean useMobVoice =
                com.smartanimals.util.EscapeMessageSettings.rollIsMobVoice(listener, RANDOM);
        String key = useMobVoice
                ? variant("message.smartmobs.escape.voice.cat", 5)
                : variant("message.smartmobs.escape.player_item", 5);
        int source = useMobVoice ? MessageSource.MOB : MessageSource.SYSTEM;
        Component message = Component.translatable(key);
        MessageHelper.sendActionBarIfEnabled(
                this.threateningPlayer,
                message,
                net.minecraft.world.entity.EntityType.getKey(this.cat.getType()).toString(),
                source,
                MessageCause.ARMED_PLAYER
        );

        lastAlarmTime = currentTime;
    }

    private String lastPhraseKey;

    private String variant(String baseKey, int count) {
        int index = RANDOM.nextInt(count);
        String key = index == 0 ? baseKey : baseKey + "_" + (index + 1);
        if (key.equals(lastPhraseKey)) {
            index = (index + 1 + RANDOM.nextInt(count - 1)) % count;
            key = index == 0 ? baseKey : baseKey + "_" + (index + 1);
        }
        lastPhraseKey = key;
        return key;
    }
}
