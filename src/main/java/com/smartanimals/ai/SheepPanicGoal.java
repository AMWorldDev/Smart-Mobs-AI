package com.smartanimals.ai;

import com.smartanimals.mechanics.SheepScareSystem;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;

public class SheepPanicGoal extends FleeWeaponPanicGoal<Sheep> {

    private static final double ADULT_SPEED = 1.65D;
    private static final double BABY_SPEED = 1.27D;

    public SheepPanicGoal(Sheep sheep) {
        super(sheep, false);
    }

    @Override
    public void start() {
        super.start();
        SheepScareSystem.tryScare(this.animal, currentThreat());
    }

    @Override
    protected boolean pausesEscape() {
        return SheepScareSystem.isActive(this.animal);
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
        return Sheep.class;
    }

    @Override
    protected String messageKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.sheep_scared_plural", 2)
                : variant("message.smartmobs.sheep_scared", 2);
    }

    @Override
    protected String mobVoiceKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.sheep_voice_herd", 2)
                : variant("message.smartmobs.sheep_voice_startle", 2);
    }

    @Override
    protected String logTag() {
        return "[SheepPanic]";
    }
}
