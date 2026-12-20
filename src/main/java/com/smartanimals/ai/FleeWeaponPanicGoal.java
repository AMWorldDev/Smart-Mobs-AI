package com.smartanimals.ai;

import com.smartanimals.util.EscapeMessageSettings;
import com.smartanimals.util.MessageCause;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageSource;
import com.smartanimals.config.PanicConfig;
import com.smartanimals.config.PanicOptimizationConfig;
import com.smartanimals.ai.panic.PanicManager;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.EnumSet;
import java.util.Random;

public abstract class FleeWeaponPanicGoal<T extends Animal> extends Goal {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final Random RANDOM = new Random();

    public static final double DETECTION_RADIUS = 5.0D;
    private static final double STOP_RADIUS = 8.0D;
    private static final double STEALTH_RADIUS = 3.0D;

    private static final double ESCAPE_DISTANCE = 4.0D;

    private static final double FATIGUE_MULTIPLIER = 1.3D / 1.5D;

    private static final int ENDURANCE_DURATION = 160;
    private static final int RECOVERY_DURATION = 100;

    private static final long MESSAGE_COOLDOWN = 40L;
    private static final long MESSAGE_COOLDOWN_EXTRA = 20L;
    private static final long MESSAGE_COOLDOWN_MAX = 80L;
    private static final long MESSAGE_REPEAT_RESET = 80L;

    protected final T animal;

    protected LivingEntity currentThreat() {
        return currentThreat;
    }

    protected boolean pausesEscape() {
        return false;
    }
    private final boolean fearless;
    private final java.util.function.Predicate<Player> threatFilter = this::isThreatCandidate;

    private LivingEntity currentThreat;

    private int enduranceTimer;
    private int recoveryTimer;

    private boolean isFatigued;

    private long lastMessageTime = -100L;
    private int messageRepeatCount = 0;
    protected FleeWeaponPanicGoal(T animal, boolean fearless) {
        this.animal = animal;
        this.fearless = fearless
                || RANDOM.nextFloat() < PanicConfig.FEARLESS_ANIMAL_CHANCE;

        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    protected abstract double adultSpeed();

    protected abstract double babySpeed();

    protected abstract Class<? extends Animal> herdClass();

    protected abstract String messageKey(boolean plural);

    protected String mobVoiceKey(boolean plural) {

        return null;
    }

    protected String mobId() {
        return net.minecraft.world.entity.EntityType.getKey(animal.getType()).toString();
    }

    private String lastPhraseKey;

    protected String variant(String baseKey, int count) {
        if (count <= 1) {
            return remember(baseKey);
        }
        int index = RANDOM.nextInt(count);
        String key = resolve(baseKey, index);
        if (key.equals(lastPhraseKey)) {
            index = (index + 1 + RANDOM.nextInt(count - 1)) % count;
            key = resolve(baseKey, index);
        }
        return remember(key);
    }

    private static String resolve(String baseKey, int index) {
        return index == 0 ? baseKey : baseKey + "_" + (index + 1);
    }

    private String remember(String key) {
        lastPhraseKey = key;
        return key;
    }

    protected String logTag() {
        return "[Panic]";
    }

    private PanicManager panicManager() {
        return PanicOptimizationConfig.ENABLED && animal.level() instanceof ServerLevel serverLevel
                ? PanicManager.get(serverLevel)
                : null;
    }

    private ItemStack threatItem(Player player) {
        PanicManager manager = panicManager();
        return manager != null ? manager.threatItem(player) : WeaponPanicUtil.getThreatItem(player);
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ANIMAL_PANIC)) {
            return false;
        }
        updateRecovery();

        if (fearless) {
            return false;
        }

        Player threat = findNearestThreat();

        if (threat == null) {
            return false;
        }

        log("Threat found for animal #" + animal.getId()
                + ": " + threat.getName().getString()
                + " at " + String.format("%.1f", Math.sqrt(animal.distanceToSqr(threat))) + " blocks");

        currentThreat = threat;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ANIMAL_PANIC)) {
            return false;
        }
        if (!(currentThreat instanceof Player player)
                || !player.isAlive()) {
            return false;
        }

        PanicManager manager = panicManager();
        if (manager != null && manager.isCalm(player)) {
            return false;
        }
        boolean groupHolds = manager != null && manager.hasGroupThreat(animal, player);
        if (!groupHolds && animal.distanceToSqr(player) > STOP_RADIUS * STOP_RADIUS) {
            return false;
        }

        return !player.isSpectator()
                && !threatItem(player).isEmpty();
    }

    @Override
    public void start() {
        recoveryTimer = 0;
        PanicManager manager = panicManager();
        if (manager != null) {
            manager.onPanicStart(animal);
        }
        escapeFromThreat();
        notifyThreat();

        MobAlertIndicator.trigger(animal, currentThreat);

        log("Panic started for animal #" + animal.getId()
                + (isFatigued ? " (fatigued)" : ""));
    }

    @Override
    public void tick() {
        if (currentThreat == null || !currentThreat.isAlive()) {
            animal.getNavigation().stop();
            return;
        }

        enduranceTimer++;

        if (!isFatigued && enduranceTimer >= ENDURANCE_DURATION) {
            isFatigued = true;
            log("Animal #" + animal.getId() + " is now fatigued");
        }

        if (animal.getNavigation().isDone() && !pausesEscape()) {
            escapeFromThreat();
        }

        notifyThreat();
    }

    @Override
    public void stop() {
        animal.getNavigation().stop();
        currentThreat = null;
        recoveryTimer = 0;
        PanicManager manager = panicManager();
        if (manager != null) {
            manager.onPanicEnd(animal);
        }

        log("Panic stopped for animal #" + animal.getId());
    }

    private void updateRecovery() {
        if (!isFatigued && enduranceTimer == 0) {
            return;
        }

        recoveryTimer++;

        if (recoveryTimer >= RECOVERY_DURATION) {
            isFatigued = false;
            enduranceTimer = 0;
            recoveryTimer = 0;

            log("Animal #" + animal.getId() + " recovered from fatigue");
        }
    }

    private void notifyThreat() {
        if (!(currentThreat instanceof Player player)
                || !player.isAlive()) {
            return;
        }

        long currentTime = animal.level().getGameTime();

        if (currentTime - lastMessageTime > MESSAGE_REPEAT_RESET) {
            messageRepeatCount = 0;
        }
        long cooldown = Math.min(MESSAGE_COOLDOWN_MAX,
                MESSAGE_COOLDOWN + (long) messageRepeatCount * MESSAGE_COOLDOWN_EXTRA);
        if (currentTime - lastMessageTime < cooldown) {
            return;
        }

        lastMessageTime = currentTime;
        messageRepeatCount++;

        if (threatItem(player).isEmpty()) {
            return;
        }

        net.minecraft.server.level.ServerPlayer threatPlayer =
                player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                        ? serverPlayer
                        : null;

        int nearbyCount = animal.level().getEntitiesOfClass(
                herdClass(),
                animal.getBoundingBox().inflate(8.0D),
                nearby -> nearby.isAlive()
        ).size();
        boolean isHerd = nearbyCount >= 5;
        boolean useMobVoice = !isHerd
                && EscapeMessageSettings.rollIsMobVoice(threatPlayer, RANDOM);
        String key = useMobVoice ? variant(itemVoiceKey(), 5) : null;
        int source = key == null ? MessageSource.SYSTEM : MessageSource.MOB;
        if (key == null) {
            key = variant(isHerd
                    ? "message.smartmobs.escape.herd_item"
                    : "message.smartmobs.escape.player_item", 5);
        }

        Component message = Component.translatable(key);
        MessageHelper.sendActionBarIfEnabled(
                player,
                message,
                mobId(),
                source,
                MessageCause.ARMED_PLAYER
        );

    }

    private String itemVoiceKey() {
        String species = net.minecraft.world.entity.EntityType.getKey(animal.getType()).getPath();
        return "message.smartmobs.escape.voice." + species;
    }

    private void escapeFromThreat() {
        if (currentThreat == null || !currentThreat.isAlive()) {
            return;
        }

        double dx = animal.getX() - currentThreat.getX();
        double dz = animal.getZ() - currentThreat.getZ();

        double distance = Math.sqrt(dx * dx + dz * dz);

        if (distance < 0.001D) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            dx = Math.cos(angle);
            dz = Math.sin(angle);
        } else {
            dx /= distance;
            dz /= distance;
        }

        double baseSpeed = animal.isBaby() ? babySpeed() : adultSpeed();
        double effectiveSpeed = (isFatigued
                ? baseSpeed * FATIGUE_MULTIPLIER
                : baseSpeed) * com.smartanimals.mechanics.Difficulty.animalSpeedMultiplier();

        PanicManager manager = panicManager();
        if (manager != null && manager.isEscapeBlocked(animal)) {
            return;
        }

        boolean navigationStarted = false;

        for (int attempt = 0; attempt < 4 && !navigationStarted; attempt++) {
            double angle;

            if (distance < 0.001D) {
                angle = RANDOM.nextDouble() * Math.PI * 2.0D;
            } else {
                double baseAngle = Math.atan2(dz, dx);
                double spread = attempt == 0
                        ? 0.0D
                        : (RANDOM.nextDouble() - 0.5D) * (Math.PI / 2.0D);
                angle = baseAngle + spread;
            }

            double targetX = animal.getX()
                    + Math.cos(angle) * ESCAPE_DISTANCE;
            double targetZ = animal.getZ()
                    + Math.sin(angle) * ESCAPE_DISTANCE;

            navigationStarted = animal.getNavigation().moveTo(
                    targetX,
                    animal.getY(),
                    targetZ,
                    effectiveSpeed
            );
        }

        if (navigationStarted) {
            if (manager != null) {
                manager.onEscapeSucceeded(animal);
            }
        } else {
            if (manager != null) {
                manager.onEscapeFailed(animal, dx, dz);
            }
            log("Animal #" + animal.getId() + " could not start escape navigation");
        }
    }

    private Player findNearestThreat() {
        PanicManager manager = panicManager();
        if (manager != null) {
            return manager.findNearestThreat(animal, threatFilter);
        }
        Player best = null;
        double bestSq = Double.MAX_VALUE;
        for (Player player : animal.level().getEntitiesOfClass(
                Player.class, animal.getBoundingBox().inflate(DETECTION_RADIUS), threatFilter)) {
            double distSq = animal.distanceToSqr(player);
            if (distSq < bestSq) {
                bestSq = distSq;
                best = player;
            }
        }
        return best;
    }

    private boolean isThreatCandidate(Player player) {
        return isThreat(animal, player, threatItem(player));
    }

    public static boolean isBaseThreat(Player player, ItemStack weapon) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && !weapon.isEmpty();
    }

    public static boolean isThreat(Animal animal, Player player, ItemStack weapon) {
        return isThreat(animal, player, weapon, PlayerThreatGeometry.capture(player));
    }

    public static boolean isThreat(
            Animal animal,
            Player player,
            ItemStack weapon,
            PlayerThreatGeometry geometry
    ) {
        if (!isBaseThreat(player, weapon)) {
            return false;
        }
        if (animal.distanceToSqr(player) > DETECTION_RADIUS * DETECTION_RADIUS) {
            return false;
        }
        if (isStealthApproach(animal, player)) {
            return false;
        }
        return isNoticeableThreat(animal, player, geometry);
    }

    public static final class PlayerThreatGeometry {

        private final double lookX;
        private final double lookZ;
        private final double lookHoriz;
        private final double velocityX;
        private final double velocityZ;
        private final double speed;

        private PlayerThreatGeometry(Player player) {
            double yawRad = -player.getYRot() * Mth.DEG_TO_RAD;
            double cosPitch = Math.cos(player.getXRot() * Mth.DEG_TO_RAD);
            this.lookX = Math.sin(yawRad) * cosPitch;
            this.lookZ = Math.cos(yawRad) * cosPitch;
            this.lookHoriz = Math.sqrt(lookX * lookX + lookZ * lookZ);
            Vec3 velocity = player.getDeltaMovement();
            this.velocityX = velocity.x;
            this.velocityZ = velocity.z;
            this.speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        }

        public static PlayerThreatGeometry capture(Player player) {
            return new PlayerThreatGeometry(player);
        }
    }

    private static boolean isNoticeableThreat(
            Animal animal,
            Player player,
            PlayerThreatGeometry geometry
    ) {
        double dx = animal.getX() - player.getX();
        double dz = animal.getZ() - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 1.0E-2D) {
            return true;
        }
        double ux = dx / dist;
        double uz = dz / dist;

        if (geometry.lookHoriz > 1.0E-3D
                && (geometry.lookX * ux + geometry.lookZ * uz) / geometry.lookHoriz
                >= PanicOptimizationConfig.LOOK_DOT_THRESHOLD) {
            return true;
        }

        return geometry.speed >= PanicOptimizationConfig.MOVE_EPSILON
                && (geometry.velocityX * ux + geometry.velocityZ * uz) / geometry.speed
                >= PanicOptimizationConfig.INTENT_TOWARD_DOT;
    }

    private static boolean isStealthApproach(Animal animal, Player player) {
        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.STEALTH_APPROACH)) {
            return false;
        }

        if (!player.isCrouching()) {
            return false;
        }

        if (animal.distanceToSqr(player) > STEALTH_RADIUS * STEALTH_RADIUS) {
            return false;
        }

        if (!isBehindAnimal(animal, player)) {
            return false;
        }

        com.smartanimals.mechanics.Mechanics.witness(
                animal,
                com.smartanimals.mechanics.Mechanic.STEALTH_APPROACH
        );
        return true;
    }

    private static boolean isBehindAnimal(Animal animal, LivingEntity entity) {
        double dx = entity.getX() - animal.getX();
        double dz = entity.getZ() - animal.getZ();

        double distance = Math.sqrt(dx * dx + dz * dz);

        if (distance < 0.001D) {
            return false;
        }

        double yaw = animal.getYRot() * Mth.DEG_TO_RAD;

        double forwardX = -Mth.sin(yaw);
        double forwardZ = Mth.cos(yaw);

        double dot = (dx * forwardX + dz * forwardZ) / distance;

        return dot < 0.0D;
    }

    private void log(String message) {
        String tag = logTag();

        if (tag != null) {
            LOGGER.debug(tag + " " + message);
        }
    }
}
