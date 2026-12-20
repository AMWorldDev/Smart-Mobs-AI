package com.smartanimals.client.mixin;

import com.smartanimals.client.SmartMobsHud;
import com.smartanimals.client.SmartAnimalsClientConfig;
import com.smartanimals.util.MessageHelper;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class SmartMobsMessageClientMixin {

    @Unique
    private static final String MARKER =
            "[SMARTMOBS]";

    @Inject(
            method = "setOverlayMessage",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$handleSmartMobsMessage(
            Component message,
            boolean animate,
            CallbackInfo ci
    ) {

        String text =
                message.getString();

        if (!text.startsWith(MARKER)) {
            return;
        }

        String cleanText = text.substring(MARKER.length()).trim();

        if (cleanText.startsWith(MessageHelper.MECHANIC_NOTICE_MARKER)) {
            if (SmartAnimalsClientConfig.getInstance().isInterestingGame()) {
                ci.cancel();
                return;
            }
            cleanText = cleanText.substring(MessageHelper.MECHANIC_NOTICE_MARKER.length()).trim();
        }

        Component cleanedMessage = Component.literal(cleanText).withStyle(message.getStyle());

        SmartMobsHud.show(cleanedMessage);

        ci.cancel();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                    + "Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("TAIL"),
            require = 0
    )
    private void smartAnimals$renderSmartMobsHudLegacy(
            GuiGraphicsExtractor gui,
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {

        SmartMobsHud.render(
                gui
        );
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("TAIL"),
            require = 0
    )
    private void smartAnimals$renderSmartMobsHud(
            GuiGraphicsExtractor gui,
            CallbackInfo ci
    ) {
        SmartMobsHud.render(gui);
    }
}