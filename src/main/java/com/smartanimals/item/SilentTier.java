package com.smartanimals.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ToolMaterial;

public class SilentTier {

    public static final ToolMaterial INSTANCE = new ToolMaterial(
            BlockTags.INCORRECT_FOR_IRON_TOOL,
            500,
            6.5F,
            2.5F,
            14,
            ItemTags.GOLD_TOOL_MATERIALS
    );

    private SilentTier() {
    }
}

