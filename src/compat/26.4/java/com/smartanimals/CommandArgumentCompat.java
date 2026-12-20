package com.smartanimals;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;

public final class CommandArgumentCompat {
    private CommandArgumentCompat() {
    }

    public static ArgumentType<Integer> integer(int minimum, int maximum) {
        return IntegerArgument.integer(minimum, maximum);
    }

    public static ArgumentType<Boolean> bool() {
        return BooleanArgument.bool();
    }

    public static ArgumentType<String> string() {
        return StringArgument.string();
    }

    public static int getInteger(CommandContext<?> context, String name) {
        return IntegerArgument.getInteger(context, name);
    }

    public static boolean getBoolean(CommandContext<?> context, String name) {
        return BooleanArgument.getBool(context, name);
    }

    public static String getString(CommandContext<?> context, String name) {
        return StringArgument.getString(context, name);
    }
}
