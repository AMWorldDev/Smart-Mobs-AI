package com.smartanimals.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class SilentBladeItem extends Item {

    public SilentBladeItem() {
        super(
                SilentTier.INSTANCE.applySwordProperties(
                        new Item.Properties()
                                .setId(ResourceKey.create(
                                        Registries.ITEM,
                                        net.minecraft.resources.Identifier.fromNamespaceAndPath("smartanimals", "silent_blade")
                                ))
                                .stacksTo(1)
                                .durability(500),
                        3,
                        -2.4F
                )
        );
    }
}

