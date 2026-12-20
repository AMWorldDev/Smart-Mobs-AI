package com.smartanimals.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class MessageHelper {

    private MessageHelper() {
    }

    private static final String PREFIX = "[SMARTMOBS] ";

    private static final String MARKER = "[SMARTMOBS]";

    private static final int MARKER_LENGTH = MARKER.length();

    public static boolean hasPrefixMarker(Component message) {
        if (message.getContents() instanceof PlainTextContents plain) {
            String text = plain.text();
            if (text.startsWith(MARKER)) {
                return true;
            }
            return text.length() < MARKER_LENGTH
                    && MARKER.startsWith(text)
                    && message.getString().startsWith(MARKER);
        }
        return false;
    }

    public static final String MECHANIC_NOTICE_MARKER = "[SMARTMOBS_MECHANIC_NOTICE]";

    public static final int RED_COLOR = 0xFF5555;

    private static int sanitizeColor(int color) {
        return color & 0x00FFFFFF;
    }

    private static Component withPrefix(
            Component message) {

        if (!message.getString()
                .startsWith("[SMARTMOBS]")) {

            return Component.literal(PREFIX)
                    .append(message.copy())
                    .withStyle(message.getStyle());
        }

        return message;
    }

    private static String translationKey(
            Component message) {

        if (message.getContents() instanceof TranslatableContents translatable) {
            return translatable.getKey();
        }

        return null;
    }

    private static String historyDescription(
            Component message) {

        String key = translationKey(message);
        if (key != null && key.startsWith("message.smartmobs.escape.")
                && message.getContents() instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs();
            if (args.length > 0 && args[0] instanceof Component itemName
                    && itemName.getContents() instanceof TranslatableContents itemContents) {
                return key + "|" + itemContents.getKey();
            }
        }

        return key != null ? key : message.getString();
    }

    public static void sendMessageIfEnabled(
            Player player,
            Component message) {

        sendMessageIfEnabled(
                player,
                message,
                null
        );
    }

    public static void sendMessageIfEnabled(
            Player player,
            Component message,
            String mobId) {

        sendMessageIfEnabled(player, message, mobId, MessageSource.UNKNOWN);
    }

    public static void sendMessageIfEnabled(
            Player player,
            Component message,
            String mobId,
            int source) {

        if (player instanceof ServerPlayer serverPlayer
                && SmartMobsMessages.isEnabled(serverPlayer)) {

            int color =
                    sanitizeColor(
                            SmartMobsMessages.getMessageColor(serverPlayer));

            serverPlayer.sendSystemMessage(
                    withPrefix(message)
                            .copy()
                            .withStyle(
                                    Style.EMPTY.withColor(color)
                            ),
                    false
            );

            com.smartanimals.network.MessageHistoryEventS2C.send(
                    serverPlayer,
                    mobId != null ? mobId : "unknown",
                    historyDescription(message),
                    true,
                    source
            );
        }
    }

    public static void sendActionBarIfEnabled(
            Player player,
            Component message) {

        sendActionBarIfEnabled(
                player,
                message,
                null
        );
    }

    public static void sendActionBarIfEnabled(
            Player player,
            Component message,
            String mobId) {

        sendActionBarIfEnabled(player, message, mobId, MessageSource.UNKNOWN);
    }

    public static void sendActionBarIfEnabled(
            Player player,
            Component message,
            String mobId,
            int source) {
        sendActionBarIfEnabled(player, message, mobId, source, MessageCause.UNKNOWN);
    }

    public static void sendActionBarIfEnabled(
            Player player,
            Component message,
            String mobId,
            int source,
            int cause) {

        if (player instanceof ServerPlayer serverPlayer
                && SmartMobsMessages.isEnabled(serverPlayer)) {

            int color =
                    sanitizeColor(
                            SmartMobsMessages.getMessageColor(serverPlayer)
                    );

            Component displayMessage = withPrefix(message);
            serverPlayer.sendSystemMessage(displayMessage.copy().withStyle(Style.EMPTY.withColor(color)), true);

            com.smartanimals.network.MessageHistoryEventS2C.send(
                    serverPlayer,
                    mobId != null ? mobId : "unknown",
                    historyDescription(message),
                    false,
                    source,
                    cause
            );
        }
    }

    public static void sendActionBarNoArchive(
            Player player,
            Component message,
            String mobId
    ) {

        if (player instanceof ServerPlayer serverPlayer
                && SmartMobsMessages.isEnabled(serverPlayer)) {

            int color =
                    sanitizeColor(
                            SmartMobsMessages.getMessageColor(serverPlayer)
                    );

            serverPlayer.sendSystemMessage(
                    withPrefix(message)
                            .copy()
                            .withStyle(Style.EMPTY.withColor(color)),
                    true
            );
        }
    }

    public static boolean areMessagesEnabled(
            Player player) {

        if (player instanceof ServerPlayer serverPlayer) {
            return SmartMobsMessages.isEnabled(serverPlayer);
        }

        return true;
    }

    public static void sendActionBarWithColorForce(
            Player player,
            Component message,
            int color) {

        if (player instanceof ServerPlayer serverPlayer) {

            serverPlayer.sendSystemMessage(
                    withPrefix(message)
                            .copy()
                            .withStyle(
                                    Style.EMPTY.withColor(sanitizeColor(color))
                            ),
                    true
            );
        }
    }
}
