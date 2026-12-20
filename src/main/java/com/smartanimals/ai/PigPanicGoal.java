package com.smartanimals.ai;

import com.smartanimals.mechanics.PigScareSystem;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.pig.Pig;

public class PigPanicGoal extends FleeWeaponPanicGoal<Pig> {

    private static final double ADULT_SPEED = 1.66D;
    private static final double BABY_SPEED = 1.36D;

    public PigPanicGoal(Pig pig) {
        super(pig, false);
    }

    @Override
    public void start() {
        super.start();
        PigScareSystem.tryScare(this.animal, currentThreat());
    }

    @Override
    protected boolean pausesEscape() {
        return PigScareSystem.isActive(this.animal);
    }

    @Override
    protected double adultSpeed() {
        return ADULT_SPEED;
    }

    @Override
    protected double babySpeed() {
        return BABY_SPEED;
    }

    @Override
    protected Class<? extends Animal> herdClass() {
        return Pig.class;
    }

    @Override
    protected String messageKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.pigs_scared", 2)
                : variant("message.smartmobs.pig_scared", 2);
    }

    @Override
    protected String mobVoiceKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.pig_voice_herd", 2)
                : variant("message.smartmobs.pig_voice_startle", 2);
    }

    @Override
    protected String logTag() {
        return "[PigPanic]";
    }
}
