package com.smartanimals.ai;

public final class PanicSystem {

    private PanicSystem() {
    }

    public static void register() {
        com.smartanimals.ai.panic.PanicManager.registerHooks();
    }
}
