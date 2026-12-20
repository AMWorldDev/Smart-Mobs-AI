package com.smartanimals.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.ai.PiglinBarterScreen;

public final class MenuScreenRegistrar {
    private MenuScreenRegistrar() {
    }

    public static void register(
            MenuType<PiglinBarterMenu> menuType,
            MenuScreens.ScreenConstructor<PiglinBarterMenu, PiglinBarterScreen> constructor
    ) {
        MenuScreens.register(menuType, constructor);
    }
}
