package com.smartanimals.client;

import com.smartanimals.ai.PiglinBarterMenuType;
import com.smartanimals.ai.PiglinBarterScreen;
import com.smartanimals.client.history.MessageHistoryScreen;
import com.smartanimals.client.history.MessageHistoryScreenV2;
import com.smartanimals.client.network.MessageHistoryClient;
import com.smartanimals.network.SmartMobsClientNetwork;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SmartAnimalsClient implements ClientModInitializer {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final int TITLE_ICON_SIZE = 20;
    private static final int TITLE_ICON_TOP = 4;
    private static final int TITLE_ICON_EDGE = 4;
    private static final int TITLE_ICON_GAP = 4;

    private static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("smartanimals", "main"));

    public static final KeyMapping MESSAGE_HISTORY_KEY = new KeyMapping(
            "key.smartanimals.message_history",
            InputConstants.Type.KEYBOARD,

            InputConstants.KEY_H,
            KEY_CATEGORY
    );

    @Override
    public void onInitializeClient() {
        SmartMobsClientNetwork.register();
        com.smartanimals.client.event.CatManualSleepWakeClient.register();
        com.smartanimals.network.BarterSyncClient.register();
        com.smartanimals.network.MobAlertClient.register();
        com.smartanimals.network.CatSleepClient.register();
        com.smartanimals.client.render.ChickenPerchClient.register();
        com.smartanimals.client.render.PiglinBarterGuiClient.register();
        com.smartanimals.client.compat.ClientCompat.registerLevelFeatures();
        MessageHistoryClient.register();
        com.smartanimals.network.GameplayTipClient.register();
        com.smartanimals.network.DiscoveryClient.register();
        com.smartanimals.network.PiglinFavoritesClient.register();
        com.smartanimals.network.PiglinDiscoveredClient.register();
        com.smartanimals.network.MechanicsClient.register();
        SmartAnimalsClientConfig.getInstance();
        GuiCacheClient.init();

        KeyMappingHelper.registerKeyMapping(MESSAGE_HISTORY_KEY);

        MenuScreenRegistrar.register(
                PiglinBarterMenuType.PIGLIN_BARTER_MENU,
                (com.smartanimals.ai.PiglinBarterMenu menu,
                        net.minecraft.world.entity.player.Inventory inventory,
                        Component title) -> new PiglinBarterScreen(menu, inventory, title)
        );

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof TitleScreen ts)) {
                return;
            }
            HistoryHubButton btn = new HistoryHubButton(
                    titleIconX(ts), TITLE_ICON_TOP, TITLE_ICON_SIZE,
                    () -> openHistoryHub(client),
                    Component.translatable("gui.smartanimals.history.title")
            );
            btn.setTooltip(Tooltip.create(Component.translatable("gui.smartanimals.history.title")));
            addTitleWidget(ts, btn);
        });

        ElytraTumbleClient.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Boolean.getBoolean("smartmobs.autoOpenHistory")
                    && client.player != null && client.gui.screen() == null) {
                openHistoryHub(client);
            }
            while (MESSAGE_HISTORY_KEY.consumeClick()) {

                if (!(client.gui.screen() instanceof MessageHistoryScreen)
                        && !(client.gui.screen() instanceof MessageHistoryScreenV2)) {
                    openHistoryHub(client);
                }
            }
        });
    }

    private static void openHistoryHub(net.minecraft.client.Minecraft client) {
        SmartAnimalsClientConfig cfg = SmartAnimalsClientConfig.getInstance();
        client.setScreenAndShow(cfg.isHistoryGuiV2()
                ? new MessageHistoryScreenV2()
                : new MessageHistoryScreen());
    }

    private static int titleIconX(TitleScreen ts) {
        int x = ts.width - TITLE_ICON_EDGE - TITLE_ICON_SIZE;
        for (int attempt = 0; attempt < 8; attempt++) {
            int nearest = -1;
            for (GuiEventListener child : ts.children()) {
                if (!(child instanceof AbstractWidget ib)) {
                    continue;
                }
                boolean sameRow = ib.getY() <= TITLE_ICON_TOP + TITLE_ICON_SIZE - 1
                        && ib.getY() + ib.getHeight() >= TITLE_ICON_TOP;
                boolean overlaps = ib.getX() < x + TITLE_ICON_SIZE && ib.getX() + ib.getWidth() > x;
                if (sameRow && overlaps && (nearest < 0 || ib.getX() < nearest)) {
                    nearest = ib.getX();
                }
            }
            if (nearest < 0) {
                return x;
            }
            int shifted = nearest - TITLE_ICON_GAP - TITLE_ICON_SIZE;
            if (shifted < TITLE_ICON_EDGE) {
                return TITLE_ICON_EDGE;
            }
            x = shifted;
        }
        return x;
    }

    private static void addTitleWidget(TitleScreen ts, GuiEventListener widget) {
        try {
            java.lang.reflect.Method add = net.minecraft.client.gui.screens.Screen.class
                    .getDeclaredMethod("addRenderableWidget", GuiEventListener.class);
            add.setAccessible(true);
            add.invoke(ts, widget);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not add the history button to the title screen", e);
        }
    }
}
