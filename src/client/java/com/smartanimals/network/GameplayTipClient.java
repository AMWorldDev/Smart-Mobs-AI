package com.smartanimals.network;

import com.smartanimals.client.SmartAnimalsClientConfig;
import com.smartanimals.client.SmartMobsHud;
import com.smartanimals.client.history.MessageHistoryManager;
import com.smartanimals.util.MessageHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayDeque;
import java.util.Deque;

@Environment(EnvType.CLIENT)
public final class GameplayTipClient {

    private static final Deque<GameplayTipS2C.GameplayTipPayload> PENDING = new ArrayDeque<>();

    private GameplayTipClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                GameplayTipS2C.GameplayTipPayload.TYPE,
                (payload, context) -> context.client().execute(() -> store(payload))
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) {
                PENDING.clear();
                return;
            }
            if (PENDING.isEmpty() || MessageHistoryManager.get().currentArchiveId() == null) {
                return;
            }
            while (!PENDING.isEmpty()) {
                store(PENDING.poll());
            }
        });
    }

    private static void store(GameplayTipS2C.GameplayTipPayload payload) {

        if (SmartAnimalsClientConfig.getInstance().isInterestingGame()) {
            return;
        }

        String tipKey = payload.tipKey();
        String mobId = payload.mobId();
        String argKey = payload.argKey();
        boolean hasArg = argKey != null && !argKey.isEmpty();

        String storedKey = hasArg ? tipKey + "|" + argKey : tipKey;
        MessageHistoryManager manager = MessageHistoryManager.get();
        boolean added = manager.addTip(storedKey, mobId);
        if (!added) {

            if (manager.currentArchiveId() == null) {
                PENDING.add(payload);
            }
            return;
        }
        if (payload.notice()) {
            flash();
        }
    }

    private static void flash() {
        if (!SmartAnimalsClientConfig.getInstance().isMessagesEnabled()) {
            return;
        }

        if (SmartAnimalsClientConfig.getInstance().isInterestingGame()) {
            return;
        }
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            return;
        }
        Component notice = Component.translatable(
                "message.smartmobs.new_tip",
                Component.translatable("gui.smartanimals.history.tab_tips")
        ).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(MessageHelper.RED_COLOR)));
        SmartMobsHud.show(notice);
    }
}