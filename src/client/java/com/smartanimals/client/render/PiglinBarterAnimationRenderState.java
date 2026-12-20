package com.smartanimals.client.render;

import java.util.UUID;

public interface PiglinBarterAnimationRenderState {

    int smartAnimals$barterPhase();

    void smartAnimals$setBarterPhase(int phase);

    float smartAnimals$barterAge();

    void smartAnimals$setBarterAge(float age);

    boolean smartAnimals$hasBought();

    void smartAnimals$setBought(boolean bought);

    UUID smartAnimals$piglinUuid();

    void smartAnimals$setPiglinUuid(UUID uuid);
}
