package com.smartanimals;

import com.smartanimals.ai.PiglinBarterMenuType;
import com.smartanimals.ai.PiglinTrust;
import com.smartanimals.ai.PanicSystem;
import com.smartanimals.effect.ModEffects;
import com.smartanimals.event.SmartMobsJoinHandler;
import com.smartanimals.item.ModItems;
import com.smartanimals.network.BarterSyncS2C;
import com.smartanimals.network.SmartMobsServerNetwork;
import com.smartanimals.potion.ModPotions;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.SmartMobsMessages;
import com.smartanimals.util.SmartMobsMessages.SettingsView;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;

import java.util.Locale;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class SmartAnimalsMod implements ModInitializer {

    @Override
    public void onInitialize() {

        com.smartanimals.config.ServerConfig.load(com.smartanimals.config.BreezeConfig.class);
        com.smartanimals.config.ServerConfig.load(com.smartanimals.config.AxolotlBucketConfig.class);
        com.smartanimals.config.ServerConfig.load(com.smartanimals.config.SnowDriftConfig.class);
        com.smartanimals.config.ServerConfig.load(com.smartanimals.config.PanicOptimizationConfig.class);

        com.smartanimals.entity.BreezeState.preload();
        com.smartanimals.entity.EndermanBucketAnimationState.preload();
        com.smartanimals.entity.ZombieAxeJumpAttackState.preload();
        com.smartanimals.entity.ZombieSwordSweepState.preload();
        com.smartanimals.entity.PiglinBarterAnimationState.preload();
        com.smartanimals.entity.SlimeStickyState.preload();
        com.smartanimals.entity.SheepScareState.preload();
        com.smartanimals.entity.CowScareState.preload();
        com.smartanimals.entity.PigScareState.preload();
        com.smartanimals.entity.ChickenScareState.preload();

        ModItems.register();
        ModSounds.register();
        ModEffects.register();
        ModPotions.register();
        PiglinTrust.registerRecovery();
        com.smartanimals.ai.SilverfishSwarmAlert.register();
        com.smartanimals.ai.DogCarpetSearchCache.register();
        com.smartanimals.ai.BeeScoutSystem.register();
        com.smartanimals.ai.EndermanPearlTeleportManager.register();
        PanicSystem.register();
        com.smartanimals.ai.MobAlertIndicator.register();
        com.smartanimals.network.CatSleepSyncS2C.register();
        com.smartanimals.network.ChickenPerchSyncS2C.register();
        com.smartanimals.network.PiglinBarterGuiSyncS2C.register();
        com.smartanimals.event.CatSleepToggleHandler.register();
        com.smartanimals.ai.TrapdoorAwareness.register();
        com.smartanimals.mechanics.Mechanics.register();
        com.smartanimals.advancement.FriendOfShadows.register();

        Registry.register(
                BuiltInRegistries.MENU,
                Identifier.tryBuild(
                        "smartanimals",
                        "piglin_barter"
                ),
                PiglinBarterMenuType.PIGLIN_BARTER_MENU
        );

        SmartMobsJoinHandler.register();

        com.smartanimals.event.CowMilkHandler.register();

        com.smartanimals.event.AxolotlBucketHandler.register();

        SmartMobsServerNetwork.register();
        BarterSyncS2C.register();
        com.smartanimals.network.MessageHistoryEventS2C.register();
        com.smartanimals.network.GameplayTipS2C.register();
        com.smartanimals.network.DiscoveryS2C.register();

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    record ColorOption(String name, int color, String translationKey) {}

                    ColorOption[] colorOptions = {
                            new ColorOption("White",   0xFFFFFF, "gui.smartanimals.color_white"),
                            new ColorOption("Green",   0x55FF55, "gui.smartanimals.color_green"),
                            new ColorOption("Red",     0xFF5555, "gui.smartanimals.color_red"),
                            new ColorOption("Yellow",  0xFFFF55, "gui.smartanimals.color_yellow"),
                            new ColorOption("Cyan",    0x55FFFF, "gui.smartanimals.color_cyan"),
                            new ColorOption("Pink",    0xFF55FF, "gui.smartanimals.color_pink"),
                            new ColorOption("Blue",    0x5555FF, "gui.smartanimals.color_blue"),
                    };

                    var messagesNode = literal("messages");
                    messagesNode
                            .then(literal("on")
                                    .executes(context -> {
                                        ServerPlayer player =
                                                context.getSource().getPlayerOrException();
                                        SmartMobsMessages.setEnabled(player, true);
                                        MessageHelper.sendActionBarIfEnabled(
                                                player,
                                                Component.translatable("message.smartmobs.cmd_messages_on"),
                                                null,
                                                com.smartanimals.util.MessageSource.SYSTEM
                                        );
                                        return 1;
                                    }))
                            .then(literal("off")
                                    .executes(context -> {
                                        ServerPlayer player =
                                                context.getSource().getPlayerOrException();
                                        SmartMobsMessages.setEnabled(player, false);
                                        MessageHelper.sendActionBarIfEnabled(
                                                player,
                                                Component.translatable("message.smartmobs.cmd_messages_off"),
                                                null,
                                                com.smartanimals.util.MessageSource.SYSTEM
                                        );
                                        return 1;
                                    }))
                            .then(literal("toggle")
                                    .executes(context -> {
                                        ServerPlayer player =
                                                context.getSource().getPlayerOrException();
                                        boolean newState =
                                                SmartMobsMessages.toggle(player);
                                        MessageHelper.sendActionBarIfEnabled(
                                                player,
                                                Component.translatable(
                                                        "message.smartmobs.cmd_messages_toggle",
                                                        newState ? "ON" : "OFF"
                                                ),
                                                null,
                                                com.smartanimals.util.MessageSource.SYSTEM
                                        );
                                        return 1;
                                    }));

                    var colorNode = literal("color");
                    for (ColorOption option : colorOptions) {
                        colorNode.then(literal(option.name.toLowerCase(Locale.ROOT))
                                .executes(context -> {
                                    ServerPlayer player =
                                            context.getSource().getPlayerOrException();
                                    SmartMobsMessages.setMessageColor(player, option.color);
                                    MessageHelper.sendActionBarIfEnabled(
                                            player,
                                            Component.translatable(
                                                    "message.smartmobs.cmd_color_changed",
                                                    Component.translatable(option.translationKey).getString()
                                            ),
                                            null,
                                            com.smartanimals.util.MessageSource.SYSTEM
                                    );
                                    return 1;
                                }));
                    }

                    var dumpSelf = literal("dump")
                            .executes(context -> {
                                ServerPlayer player =
                                        context.getSource().getPlayerOrException();
                                dumpSettings(player);
                                return 1;
                            });

                    var setallOpacity = argument("opacity", CommandArgumentCompat.integer(0, 100))
                            .executes(context -> {
                                doSetAll(context);
                                return 1;
                            });
                    var setallFont = argument("fontIndex", CommandArgumentCompat.integer(0, 21))
                            .then(setallOpacity);
                    var setallCustom = argument("custom", CommandArgumentCompat.string())
                            .then(setallFont);
                    var setallColorIndex = argument("colorIndex", CommandArgumentCompat.integer(0, 52))
                            .then(setallCustom);
                    var setallColor = argument("color", CommandArgumentCompat.string())
                            .then(setallColorIndex);
                    var setallEnabled = argument("enabled", CommandArgumentCompat.bool())
                            .then(setallColor);
                    var setallUuid = argument("uuid", CommandArgumentCompat.string())
                            .then(setallEnabled);
                    var setallNode = literal("setall")
                            .then(setallUuid);

                    var getNode = literal("get")
                            .then(argument("uuid", CommandArgumentCompat.string())
                                    .executes(context -> {
                                        doGet(context);
                                        return 1;
                                    }));

                    dispatcher.register(
                            literal("smartmobs")
                                    .then(messagesNode)
                                    .then(colorNode)
                                    .then(dumpSelf)
                                    .then(setallNode)
                                    .then(getNode)
                    );
                }
        );
    }

    private static void dumpSettings(ServerPlayer player) {
        boolean enabled = SmartMobsMessages.isEnabled(player);
        int color = SmartMobsMessages.getMessageColor(player);
        int colorIndex = SmartMobsMessages.getColorIndex(player);
        int customColor = SmartMobsMessages.getCustomColor(player);
        int font = SmartMobsMessages.getFontIndex(player);
        int opacity = SmartMobsMessages.getOpacity(player);

        String hex = String.format("#%06X", color & 0x00FFFFFF);
        Component msg = Component.translatable(
                "message.smartmobs.dump_settings",
                enabled ? "true" : "false",
                hex,
                String.valueOf(colorIndex),
                String.valueOf(customColor),
                String.valueOf(font),
                String.valueOf(opacity)
        );
        player.sendSystemMessage(msg, false);
    }

    private static void doSetAll(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getServer().overworld();

        UUID id;
        try {
            id = UUID.fromString(
                    CommandArgumentCompat.getString(context, "uuid"));
        } catch (IllegalArgumentException e) {
            context.getSource().sendFailure(
                    Component.literal("Invalid UUID format"));
            return;
        }

        boolean enabled = CommandArgumentCompat.getBoolean(context, "enabled");

        int color;
        try {
            color = parseHexColor(
                    CommandArgumentCompat.getString(context, "color"));
        } catch (IllegalArgumentException e) {
            context.getSource().sendFailure(
                    Component.literal("Invalid color hex value"));
            return;
        }

        int colorIndex = CommandArgumentCompat.getInteger(context, "colorIndex");
        String customStr = CommandArgumentCompat.getString(context, "custom");
        int customColor;
        if (customStr.equalsIgnoreCase("-1")) {
            customColor = -1;
        } else {
            try {
                customColor = parseHexColor(customStr);
            } catch (IllegalArgumentException e) {
                context.getSource().sendFailure(
                        Component.literal("Invalid custom color hex value"));
                return;
            }
        }
        int fontIndex = CommandArgumentCompat.getInteger(context, "fontIndex");
        int opacity = CommandArgumentCompat.getInteger(context, "opacity");

        SmartMobsMessages.setSettings(
                level, id,
                enabled, color, colorIndex, customColor,
                fontIndex, opacity
        );

        String hex = String.format("#%06X", color & 0x00FFFFFF);
        String customHex = customColor < 0 ? "-1" : String.format("#%06X", customColor & 0x00FFFFFF);
        Component msg = Component.translatable(
                "message.smartmobs.setall_result",
                id.toString(),
                enabled ? "true" : "false",
                hex,
                String.valueOf(colorIndex),
                customHex,
                String.valueOf(fontIndex),
                String.valueOf(opacity)
        );
        context.getSource().sendSuccess(() -> msg, true);
    }

    private static void doGet(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getServer().overworld();

        UUID id;
        try {
            id = UUID.fromString(
                    CommandArgumentCompat.getString(context, "uuid"));
        } catch (IllegalArgumentException e) {
            context.getSource().sendFailure(
                    Component.literal("Invalid UUID format"));
            return;
        }
        SettingsView s = SmartMobsMessages.getSettings(level, id);

        String hex = String.format("#%06X", s.color & 0x00FFFFFF);
        String customHex = s.customColor < 0 ? "-1" : String.format("#%06X", s.customColor & 0x00FFFFFF);
        Component msg = Component.translatable(
                "message.smartmobs.get_result",
                id.toString(),
                s.enabled ? "true" : "false",
                hex,
                String.valueOf(s.colorIndex),
                customHex,
                String.valueOf(s.fontIndex),
                String.valueOf(s.opacity)
        );
        context.getSource().sendSuccess(() -> msg, true);
    }

    private static int parseHexColor(String s) {
        String t = s.startsWith("#") ? s.substring(1) : s;
        return Integer.parseUnsignedInt(t, 16) & 0x00FFFFFF;
    }

}
