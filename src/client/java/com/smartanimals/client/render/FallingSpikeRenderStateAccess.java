package com.smartanimals.client.render;

public interface FallingSpikeRenderStateAccess {
    void smartAnimals$setFlightTilt(float axisX, float axisZ, float angle);

    float smartAnimals$getTiltAxisX();

    float smartAnimals$getTiltAxisZ();

    float smartAnimals$getTiltAngle();
}
