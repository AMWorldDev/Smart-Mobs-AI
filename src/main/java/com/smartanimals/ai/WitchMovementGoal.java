package com.smartanimals.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.Random;

public class WitchMovementGoal extends Goal {

    private final Witch witch;
    private final Random random = new Random();

    private int moveCooldown;

    private int activeTicks;

    private double targetX;
    private double targetY;
    private double targetZ;

    private static final int MAX_DASH_TICKS = 30;

    public WitchMovementGoal(Witch witch) {

        this.witch = witch;

        this.setFlags(
                EnumSet.of(Flag.MOVE)
        );

        this.moveCooldown =
                20 + this.random.nextInt(40);
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.WITCH_MOVEMENT)) {
            return false;
        }

        if (this.moveCooldown > 0) {
            this.moveCooldown--;
            return false;
        }

        if (!(this.witch.getTarget() instanceof Player player)) {
            return false;
        }

        if (!player.isAlive()) {
            return false;
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.WITCH_MOVEMENT)) {
            return false;
        }

        return this.activeTicks < MAX_DASH_TICKS
                && !this.witch.getNavigation().isDone();
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.witch, com.smartanimals.mechanics.Mechanic.WITCH_MOVEMENT);

        this.moveCooldown =
                30 + this.random.nextInt(50);

        this.activeTicks = 0;

        chooseNewPosition();
    }

    @Override
    public void tick() {
        this.activeTicks++;

        if (this.witch.getNavigation().isDone()
                && this.activeTicks > 5) {
            return;
        }

        this.witch.getNavigation().moveTo(
                this.targetX,
                this.targetY,
                this.targetZ,
                1.0D
        );
    }

    @Override
    public void stop() {

        this.witch.getNavigation().stop();
    }

    private void chooseNewPosition() {

        double offsetX =
                (this.random.nextDouble() - 0.5D) * 6.0D;

        double offsetZ =
                (this.random.nextDouble() - 0.5D) * 6.0D;

        double offsetY =
                (this.random.nextDouble() - 0.5D) * 2.0D;

        this.targetX =
                this.witch.getX() + offsetX;

        this.targetY =
                this.witch.getY() + offsetY;

        this.targetZ =
                this.witch.getZ() + offsetZ;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
