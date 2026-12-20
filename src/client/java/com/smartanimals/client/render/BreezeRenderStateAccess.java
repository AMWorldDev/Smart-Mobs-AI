package com.smartanimals.client.render;

public interface BreezeRenderStateAccess {

    int SURFACE_NONE = 0;
    int SURFACE_CEILING = 1;
    int SURFACE_WALL = 2;

    int SURFACE_JUMP_OFF = 3;

    boolean smartAnimals$isDecoy();

    void smartAnimals$setDecoy(boolean value);

    int smartAnimals$getClimbMode();

    void smartAnimals$setClimbMode(int mode);

    float smartAnimals$wallPitch();

    void smartAnimals$advanceWallPitch(float target);
}
