package com.smartanimals.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockBehaviour.BlockStateBase.class)
public interface LegacySolidAccessor {
    @Accessor("legacySolid")
    boolean smartAnimals$isLegacySolid();
}
