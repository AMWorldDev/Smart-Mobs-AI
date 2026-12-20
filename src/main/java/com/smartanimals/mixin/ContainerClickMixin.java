package com.smartanimals.mixin;

import com.smartanimals.ai.panic.PanicManager;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public class ContainerClickMixin {

    @Inject(method = "clicked", at = @At("HEAD"))
    private void smartAnimals$containerClick(
            int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        PanicManager.markPlayerAction(player, "container_click");
    }
}