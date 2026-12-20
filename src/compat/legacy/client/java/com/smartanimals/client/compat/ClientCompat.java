package com.smartanimals.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class ClientCompat {

    private static final SoundEvent[] TAB_CLICK = {
            SoundEvents.POWDER_SNOW_BREAK, SoundEvents.GLASS_BREAK
    };
    private static int tabIdx = 0;

    private ClientCompat() {
    }

    public static void playTabClickSound() {
        Minecraft mc = Minecraft.getInstance();
        int idx = tabIdx++ % TAB_CLICK.length;
        float pitch = 0.9F + (idx % 3) * 0.1F;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(TAB_CLICK[idx], 0.55F, pitch));
    }

    public static void playHubBreakSound() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.GLASS_BREAK, 0.9F, 0.9F));
    }

    public static void registerLevelFeatures() {
    }
}
