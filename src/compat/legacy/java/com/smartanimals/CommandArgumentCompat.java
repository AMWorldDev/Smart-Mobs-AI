package com.smartanimals;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

public final class CommandArgumentCompat {
    private CommandArgumentCompat() {
    }

    public static ArgumentType<Integer> integer(int minimum, int maximum) {
        return IntegerArgumentType.integer(minimum, maximum);
    }

    public static ArgumentType<Boolean> bool() {
        return BoolArgumentType.bool();
    }

    public static ArgumentType<String> string() {
        return StringArgumentType.string();
    }

    public static int getInteger(CommandContext<?> context, String name) {
        return IntegerArgumentType.getInteger(context, name);
    }

    public static boolean getBoolean(CommandContext<?> context, String name) {
        return BoolArgumentType.getBool(context, name);
    }

    public static String getString(CommandContext<?> context, String name) {
        return StringArgumentType.getString(context, name);
    }
}
