package com.smartanimals.client.mixin;

import com.smartanimals.client.render.PiglinBarterAnimationRenderState;

import net.minecraft.client.renderer.entity.state.PiglinRenderState;

import org.spongepowered.asm.mixin.Mixin;

import java.util.UUID;

@Mixin(PiglinRenderState.class)
public class PiglinBarterRenderStateMixin implements PiglinBarterAnimationRenderState {
    private int smartAnimals$barterPhase;
    private float smartAnimals$barterAge;
    private boolean smartAnimals$bought;
    private UUID smartAnimals$piglinUuid;

    @Override
    public int smartAnimals$barterPhase() {
        return smartAnimals$barterPhase;
    }

    @Override
    public void smartAnimals$setBarterPhase(int phase) {
        smartAnimals$barterPhase = phase;
    }

    @Override
    public float smartAnimals$barterAge() {
        return smartAnimals$barterAge;
    }

    @Override
    public void smartAnimals$setBarterAge(float age) {
        smartAnimals$barterAge = age;
    }

    @Override
    public boolean smartAnimals$hasBought() {
        return smartAnimals$bought;
    }

    @Override
    public void smartAnimals$setBought(boolean bought) {
        smartAnimals$bought = bought;
    }

    @Override
    public UUID smartAnimals$piglinUuid() {
        return smartAnimals$piglinUuid;
    }

    @Override
    public void smartAnimals$setPiglinUuid(UUID uuid) {
        smartAnimals$piglinUuid = uuid;
    }
}
