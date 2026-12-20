package com.smartanimals.ai;

import com.smartanimals.mechanics.CowScareSystem;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;

public class CowPanicGoal extends FleeWeaponPanicGoal<Cow> {

    private static final double ADULT_SPEED = 2.075D;
    private static final double BABY_SPEED = 1.7D;

    public CowPanicGoal(Cow cow, boolean fearless) {
        super(cow, fearless);
    }

    @Override
    public void start() {
        super.start();
        CowScareSystem.tryScare(this.animal, currentThreat());
    }

    @Override
    protected boolean pausesEscape() {
        return CowScareSystem.isActive(this.animal);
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
        return Cow.class;
    }

    @Override
    protected String messageKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.cows_scared", 2)
                : variant("message.smartmobs.cow_scared", 2);
    }

    @Override
    protected String mobVoiceKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.cow_voice_herd", 2)
                : variant("message.smartmobs.cow_voice_startle", 2);
    }

    @Override
    protected String logTag() {
        return "[CowPanic]";
    }
}
