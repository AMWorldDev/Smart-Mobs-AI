package com.smartanimals.ai;

import net.minecraft.core.BlockPos;

public interface BeeScoutData {
    int smartAnimals$getRole();

    String smartAnimals$getColonyDimension();

    long smartAnimals$getHivePos();

    int smartAnimals$getScoutPhase();

    long smartAnimals$getScoutTarget();

    double smartAnimals$getScoutScore();

    long smartAnimals$getScoutDeadline();

    void smartAnimals$setColony(int role, String dimension, long hivePos);

    void smartAnimals$setScoutTrip(int phase, BlockPos target, double score, long deadline);

    void smartAnimals$setScoutPhase(int phase);
}
