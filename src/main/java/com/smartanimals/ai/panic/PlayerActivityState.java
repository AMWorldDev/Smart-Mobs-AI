package com.smartanimals.ai.panic;

public enum PlayerActivityState {
    ACTIVE,
    LOW_ACTIVITY,
    INTERACTING,
    IDLE,
    RESUMING;

    public boolean isCalm() {
        return this == IDLE;
    }
}