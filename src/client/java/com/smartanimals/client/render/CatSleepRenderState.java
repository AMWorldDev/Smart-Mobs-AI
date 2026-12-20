package com.smartanimals.client.render;

public interface CatSleepRenderState {

    int SA_PHASE_NONE = 0;
    int SA_PHASE_FALL_ASLEEP = 1;
    int SA_PHASE_SLEEPING = 2;
    int SA_PHASE_WAKE_UP = 3;

    int sa$sleepPhase();

    float sa$sleepAge();

    boolean sa$isManualSleep();

    void sa$setSleepPhase(int phase);

    void sa$setSleepAge(float age);

    void sa$setManualSleep(boolean manual);
}
