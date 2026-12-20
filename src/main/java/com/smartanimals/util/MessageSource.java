package com.smartanimals.util;

public final class MessageSource {

    public static final int UNKNOWN = 0;
    public static final int MOB = 1;
    public static final int SYSTEM = 2;

    private MessageSource() {
    }

    public static boolean isKnown(int source) {
        return source == MOB || source == SYSTEM;
    }
}
