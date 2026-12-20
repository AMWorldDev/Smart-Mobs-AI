package com.smartanimals.ai;

import com.smartanimals.mechanics.ChickenScareSystem;

import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;

public class ChickenPanicGoal extends FleeWeaponPanicGoal<Chicken> {

    private static final double ADULT_SPEED = 1.65D;
    private static final double BABY_SPEED = 1.65D;

    public ChickenPanicGoal(Chicken chicken) {
        super(chicken, false);
    }

    @Override
    public void start() {
        super.start();
        ChickenScareSystem.tryScare(this.animal, currentThreat());
    }

    @Override
    protected boolean pausesEscape() {
        return ChickenScareSystem.isActive(this.animal);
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
        return Chicken.class;
    }

    @Override
    protected String messageKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.chickens_scared", 2)
                : variant("message.smartmobs.chicken_scared", 2);
    }

    @Override
    protected String mobVoiceKey(boolean plural) {
        return plural
                ? variant("message.smartmobs.chicken_voice_herd", 2)
                : variant("message.smartmobs.chicken_voice_startle", 2);
    }

    @Override
    protected String logTag() {
        return "[ChickenPanic]";
    }
}
