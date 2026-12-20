package com.smartanimals.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.equine.Horse;

import java.util.EnumSet;
import java.util.List;

public class HorseHerdGoal extends Goal {

    private final Horse horse;
    private final double speed;
    private final NavigationRepath<Horse> repath = new NavigationRepath<>();
    private final EntityQueryBuffer<Horse> nearbyHorseQuery =
            new EntityQueryBuffer<>(Horse.class);

    private Horse targetHorse;

    private static final int SEARCH_RADIUS = 12;
    private static final double MIN_DISTANCE = 4.0D;
    private static final int CHECK_COOLDOWN = 10;

    private int checkTimer;

    private long nextScanTime = -1L;

    public HorseHerdGoal(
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
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_HERD)) {
            return false;
        }

        long now = this.horse.level().getGameTime();
        if (this.nextScanTime < 0L) {
            this.nextScanTime = now + CHECK_COOLDOWN;
            return false;
        }
        if (now < this.nextScanTime) {
            return false;
        }
        this.nextScanTime = now + CHECK_COOLDOWN;

        List<Horse> nearbyHorses = this.nearbyHorseQuery.find(
                this.horse.level(),
                this.horse.getBoundingBox().inflate(SEARCH_RADIUS),
                other -> other != this.horse && other.isAlive()
        );

        if (nearbyHorses.isEmpty()) {
            this.checkTimer = CHECK_COOLDOWN;
            return false;
        }

        this.targetHorse = findNearestIn(nearbyHorses);

        this.checkTimer = CHECK_COOLDOWN;

        if (this.targetHorse == null) {
            return false;
        }

        double distance =
                this.horse.distanceToSqr(
                        this.targetHorse
                );

        return distance >
                MIN_DISTANCE * MIN_DISTANCE;
    }

    private Horse findNearestIn(List<Horse> candidates) {

        Horse nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (Horse candidate : candidates) {

            double dist =
                    this.horse.distanceToSqr(
                            candidate
                    );

            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = candidate;
            }
        }

        return nearest;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.HORSE_HERD)) {
            return false;
        }

        if (this.targetHorse == null) {
            return false;
        }

        if (!this.targetHorse.isAlive()) {
            return false;
        }

        double distance =
                this.horse.distanceToSqr(
                        this.targetHorse
                );

        return distance >
                MIN_DISTANCE * MIN_DISTANCE;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.horse, com.smartanimals.mechanics.Mechanic.HORSE_HERD);

        this.repath.reset();
        this.checkTimer = CHECK_COOLDOWN;
        moveToHerd();
    }

    @Override
    public void tick() {

        if (this.targetHorse == null) {
            return;
        }

        if (this.horse.getNavigation().isDone()) {

            if (this.checkTimer > 0) {
                this.checkTimer--;
            } else {
                this.targetHorse = findNearestHorse();
                this.checkTimer = CHECK_COOLDOWN;
            }

            if (this.targetHorse != null) {
                moveToHerd();
            }
        }
    }

    @Override
    public void stop() {

        this.targetHorse = null;
        this.checkTimer = 0;
        this.repath.reset();

        this.horse
                .getNavigation()
                .stop();
    }

    private void moveToHerd() {

        if (this.targetHorse == null) {
            return;
        }

        if (!this.repath.shouldRepath(
                this.targetHorse, this.horse.level().getGameTime(), this.horse.getNavigation())) {
            return;
        }

        this.horse
                .getNavigation()
                .moveTo(
                        this.targetHorse,
                        this.speed
                );
    }

    private Horse findNearestHorse() {

        List<Horse> nearbyHorses = this.nearbyHorseQuery.find(
                this.horse.level(),
                this.horse.getBoundingBox().inflate(SEARCH_RADIUS),
                other -> other != this.horse && other.isAlive()
        );

        if (nearbyHorses.isEmpty()) {
            return null;
        }

        return findNearestIn(nearbyHorses);
    }
}

