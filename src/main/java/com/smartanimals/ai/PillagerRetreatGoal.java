package com.smartanimals.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumSet;
import java.util.Random;

public class PillagerRetreatGoal extends Goal {

    private final Pillager pillager;

    private static final double MIN_DISTANCE = 4.0D;

    private static final double RETREAT_DISTANCE = 7.0D;

    private static final double SPEED = 1.0D;

    private static final Random RANDOM =
            new Random();

    private Player target;

    private double targetX;
    private double targetY;
    private double targetZ;

    private int reloadTicksLeft;

    public PillagerRetreatGoal(
            Pillager pillager) {

        this.pillager = pillager;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.PILLAGER_RETREAT)) {
            return false;
        }

        if (this.pillager.getTarget() == null) {
            return false;
        }

        if (!(this.pillager.getTarget()
                instanceof Player)) {

            return false;
        }

        Player player =
                (Player) this.pillager.getTarget();

        if (!player.isAlive()) {
            return false;
        }

        if (this.pillager.distanceToSqr(player)
                >= MIN_DISTANCE * MIN_DISTANCE) {

            return false;
        }

        this.target = player;

        chooseRetreatPosition();

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.PILLAGER_RETREAT)) {
            return false;
        }

        if (this.target == null) {
            return false;
        }

        if (!this.target.isAlive()) {
            return false;
        }

        if (!smartAnimals$isCrossbowCharged()) {
            return true;
        }

        return this.pillager.distanceToSqr(
                this.target
        ) < MIN_DISTANCE * MIN_DISTANCE;
    }

    private boolean smartAnimals$isCrossbowCharged() {
        InteractionHand hand =
                ProjectileUtil.getWeaponHoldingHand(this.pillager, Items.CROSSBOW);
        return CrossbowItem.isCharged(this.pillager.getItemInHand(hand));
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.pillager, com.smartanimals.mechanics.Mechanic.PILLAGER_RETREAT);

        retreat();
    }

    @Override
    public void tick() {

        if (this.pillager.getNavigation().isDone()) {

            chooseRetreatPosition();

            retreat();
        }

        this.pillager.getLookControl().setLookAt(
                this.target.getX(),
                this.target.getEyeY(),
                this.target.getZ()
        );

        tickReload();
        tickShootWhileRetreating();
    }

    @Override
    public void stop() {

        this.target = null;
        this.reloadTicksLeft = 0;
        this.pillager.setChargingCrossbow(false);

        this.pillager.getNavigation().stop();
    }

    private void tickReload() {

        InteractionHand hand =
                ProjectileUtil.getWeaponHoldingHand(this.pillager, Items.CROSSBOW);

        ItemStack crossbow =
                this.pillager.getItemInHand(hand);

        if (!crossbow.is(Items.CROSSBOW)) {
            return;
        }

        if (CrossbowItem.isCharged(crossbow)) {
            this.reloadTicksLeft = 0;
            this.pillager.setChargingCrossbow(false);
            return;
        }

        if (this.reloadTicksLeft <= 0) {
            this.reloadTicksLeft =
                    CrossbowItem.getChargeDuration(crossbow, this.pillager);
            this.pillager.setChargingCrossbow(true);
            return;
        }

        this.reloadTicksLeft--;

        if (this.reloadTicksLeft <= 0) {
            crossbow.set(
                    net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
                    net.minecraft.world.item.component.ChargedProjectiles.ofNonEmpty(
                            java.util.List.of(new ItemStack(net.minecraft.world.item.Items.ARROW))
                    )
            );
            this.pillager.setChargingCrossbow(false);
        }
    }

    private void tickShootWhileRetreating() {

        if (this.target == null) {
            return;
        }

        InteractionHand hand =
                ProjectileUtil.getWeaponHoldingHand(this.pillager, Items.CROSSBOW);

        if (!CrossbowItem.isCharged(this.pillager.getItemInHand(hand))) {
            return;
        }

        if (!this.pillager.getSensing().hasLineOfSight(this.target)) {
            return;
        }

        this.pillager.performCrossbowAttack(this.target, 1.6F);
    }

    private void chooseRetreatPosition() {

        if (this.target == null) {
            return;
        }

        double dx =
                this.pillager.getX()
                - this.target.getX();

        double dz =
                this.pillager.getZ()
                - this.target.getZ();

        double distance =
                Math.sqrt(
                        dx * dx +
                        dz * dz
                );

        if (distance < 0.001D) {

            double angle =
                    RANDOM.nextDouble()
                    * Math.PI * 2.0D;

            dx = Math.cos(angle);
            dz = Math.sin(angle);

        } else {

            dx /= distance;
            dz /= distance;
        }

        double randomAngle =
                (RANDOM.nextDouble() - 0.5D)
                * 0.7D;

        double rotatedX =
                dx * Math.cos(randomAngle)
                - dz * Math.sin(randomAngle);

        double rotatedZ =
                dx * Math.sin(randomAngle)
                + dz * Math.cos(randomAngle);

        dx = rotatedX;
        dz = rotatedZ;

        this.targetX =
                this.pillager.getX()
                + dx * RETREAT_DISTANCE;

        this.targetY =
                this.pillager.getY();

        this.targetZ =
                this.pillager.getZ()
                + dz * RETREAT_DISTANCE;
    }

    private void retreat() {

        this.pillager.getNavigation().moveTo(
                this.targetX,
                this.targetY,
                this.targetZ,
                SPEED
        );
    }
}

