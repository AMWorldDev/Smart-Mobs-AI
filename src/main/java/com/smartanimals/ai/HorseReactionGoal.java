package com.smartanimals.ai;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.EnumSet;
import java.util.List;

public class HorseReactionGoal extends Goal {

    private final Horse horse;
    private final double speed;
    private final EntityQueryBuffer<Horse> nearbyHorseQuery =
            new EntityQueryBuffer<>(Horse.class);

    private Horse herdHorse;
    private final NavigationRepath<Horse> repath = new NavigationRepath<>();

    private int reactionTime;
    private int checkCooldown;
    private long nextSearchTime = -1L;

    private static final int EVENT_SCAN_INTERVAL_TICKS = 10;
    private static final EntityTypeTest<Entity, Entity> ENTITY_TYPE =
            EntityTypeTest.forClass(Entity.class);

    private long nextEventScanGameTime;
    private boolean nearbyEventCached;

    private static final int REACTION_TIME = 160;
    private static final int CHECK_COOLDOWN = 20;
    private static final int SEARCH_COOLDOWN = 5;

    private static final double EVENT_RADIUS = 12.0D;
    private static final double HERD_SEARCH_RADIUS = 16.0D;

    public HorseReactionGoal(
            Horse horse,
            double speed) {

        this.horse = horse;
        this.speed = speed;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_REACTION)) {
            return false;
        }

        if (this.horse.isVehicle()) {
            return false;
        }

        if (!hasNearbyEvent()) {
            return false;
        }

        long now = this.horse.level().getGameTime();
        if (this.nextSearchTime < 0L) {
            this.nextSearchTime = now + SEARCH_COOLDOWN;
            return false;
        }
        if (now < this.nextSearchTime) {
            return false;
        }
        this.nextSearchTime = now + SEARCH_COOLDOWN;

        this.herdHorse =
                findNearestHorse();

        return this.herdHorse != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_REACTION)) {
            return false;
        }

        if (this.horse.isVehicle()) {
            return false;
        }

        if (this.reactionTime <= 0) {
            return false;
        }

        if (hasNearbyEvent()) {
            return true;
        }

        return this.herdHorse != null
                && this.herdHorse.isAlive()
                && this.horse.distanceToSqr(
                        this.herdHorse
                ) > 36.0D;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.horse, com.smartanimals.mechanics.Mechanic.HORSE_REACTION);

        this.repath.reset();
        this.reactionTime =
                REACTION_TIME;

        this.checkCooldown = 0;

        moveCloserToHerd();
    }

    @Override
    public void tick() {

        if (this.horse.isVehicle()) {
            return;
        }

        this.reactionTime--;

        if (this.checkCooldown > 0) {
            this.checkCooldown--;
        }

        if (this.checkCooldown <= 0) {

            this.herdHorse =
                    findNearestHorse();

            this.checkCooldown =
                    CHECK_COOLDOWN;
        }

        if (this.herdHorse == null) {
            return;
        }

        if (!this.herdHorse.isAlive()) {
            return;
        }

        if (this.horse.distanceToSqr(
                this.herdHorse
        ) <= 16.0D) {

            this.horse
                    .getNavigation()
                    .stop();

            return;
        }

        moveCloserToHerd();
    }

    @Override
    public void stop() {

        this.reactionTime = 0;
        this.checkCooldown = 0;

        this.herdHorse = null;
        this.repath.reset();

        this.horse
                .getNavigation()
                .stop();
    }

    private boolean hasNearbyEvent() {

        if (this.horse.level().isThundering()) {
            return true;
        }

        long now = this.horse.level().getGameTime();
        if (now >= this.nextEventScanGameTime) {
            this.nextEventScanGameTime = now + EVENT_SCAN_INTERVAL_TICKS;
            this.nearbyEventCached = this.horse.level().hasEntities(
                    ENTITY_TYPE,
                    this.horse.getBoundingBox().inflate(EVENT_RADIUS),
                    entity -> entity instanceof Enemy && entity.isAlive()
            );
        }
        return this.nearbyEventCached;
    }

    private Horse findNearestHorse() {

        Horse nearest = null;

        double nearestDistance =
                Double.MAX_VALUE;

        List<Horse> nearbyHorses = this.nearbyHorseQuery.find(
                this.horse.level(),
                this.horse.getBoundingBox().inflate(HERD_SEARCH_RADIUS),
                otherHorse -> otherHorse != this.horse && otherHorse.isAlive()
        );

        for (Horse otherHorse : nearbyHorses) {

            double distance =
                    this.horse.distanceToSqr(
                            otherHorse
                    );

            if (distance < nearestDistance) {

                nearestDistance =
                        distance;

                nearest =
                        otherHorse;
            }
        }

        return nearest;
    }

    private void moveCloserToHerd() {

        if (this.herdHorse == null) {
            return;
        }

        if (!this.repath.shouldRepath(
                this.herdHorse, this.horse.level().getGameTime(), this.horse.getNavigation())) {
            return;
        }

        this.horse
                .getNavigation()
                .moveTo(
                        this.herdHorse,
                        this.speed
                );
    }
}

