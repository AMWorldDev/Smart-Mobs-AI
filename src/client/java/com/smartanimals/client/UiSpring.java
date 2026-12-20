package com.smartanimals.client;

final class UiSpring {

    private static final float SUB_STEP = 1.0f / 240.0f;

    private static final float MIN_STEP = 1.0f / 1000000.0f;

    private static final float SETTLE_EPSILON = 0.0001f;

    float value;

    private float velocity;

    UiSpring(float value) {
        this.value = value;
    }

    float step(float target, float dt, float omega, float damping) {

        if (Math.abs(target - value) <= SETTLE_EPSILON
                && Math.abs(velocity) <= SETTLE_EPSILON) {
            value = target;
            velocity = 0.0f;
            return value;
        }
        float remaining = Math.max(0.0f, dt);
        while (remaining > MIN_STEP) {
            float h = Math.min(remaining, SUB_STEP);
            remaining -= h;
            float accel = omega * omega * (target - value) - 2.0f * damping * omega * velocity;
            velocity += accel * h;
            value += velocity * h;
        }
        return value;
    }

    void snap(float to) {
        value = to;
        velocity = 0.0f;
    }
}
