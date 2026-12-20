package com.smartanimals.ai;

import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.Witch;

public class WitchPotionSpeedGoal extends RangedAttackGoal {

    private final Witch witch;

    public WitchPotionSpeedGoal(
            Witch witch,
            double speed,
            int attackInterval,
            float attackRadius) {

        super(
                witch,
                speed,
                attackInterval,
                attackRadius
        );

        this.witch = witch;
    }

    @Override
    public void start() {
        super.start();
        com.smartanimals.mechanics.Mechanics.witness(
                this.witch,
                com.smartanimals.mechanics.Mechanic.WITCH_POTION_SPEED
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.WITCH_POTION_SPEED)) {
            return false;
        }

        if (!this.witch.isAlive()) {
            return false;
        }

        if (this.witch.getTarget() == null) {
            return false;
        }

        if (!this.witch.getTarget().isAlive()) {
            return false;
        }

        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.WITCH_POTION_SPEED)) {
            return false;
        }

        if (!this.witch.isAlive()) {
            return false;
        }

        if (this.witch.getTarget() == null) {
            return false;
        }

        if (!this.witch.getTarget().isAlive()) {
            return false;
        }

        return super.canContinueToUse();
    }
}
