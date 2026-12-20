package com.smartanimals.client;

import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.ai.PiglinBarterScreen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.inventory.MenuType;

public final class MenuScreenRegistrar {
    private MenuScreenRegistrar() {
    }

    @SuppressWarnings("unchecked")
    public static void register(
            MenuType<PiglinBarterMenu> menuType,
            MenuScreens.ScreenConstructor<PiglinBarterMenu, PiglinBarterScreen> constructor
    ) {
        WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> registry =
                (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) (Object)
                        BuiltInClientRegistries.MENU_SCREEN;
        MenuScreens.register(registry, menuType, constructor);
    }
}
