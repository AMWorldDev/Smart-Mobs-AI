package com.smartanimals.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public final class ModItems {

    public static final Item SILENT_BLADE = Registry.register(
            BuiltInRegistries.ITEM,
            Identifier.fromNamespaceAndPath(
                    "smartanimals",
                    "silent_blade"
            ),
            new SilentBladeItem()
    );

    private ModItems() {
    }

    public static void register() {
    }
}

