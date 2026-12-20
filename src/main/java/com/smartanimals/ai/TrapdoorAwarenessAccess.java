package com.smartanimals.ai;

public interface TrapdoorAwarenessAccess {
    boolean smartAnimals$isTrapdoorAwarenessInitialized();

    boolean smartAnimals$hasTrapdoorAwareness();

    void smartAnimals$setTrapdoorAwareness(boolean initialized, boolean aware);

    int smartAnimals$getTrapdoorAwarenessRollVersion();

    void smartAnimals$setTrapdoorAwarenessRollVersion(int version);
}
