package com.smartanimals.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;

import java.util.Optional;

public final class ClientCompat {

    private static final BlockSoundCollection<Optional<Holder<SoundEvent>>>[] TAB_ICE =
            new BlockSoundCollection[]{
                    SoundEvents.ICE, SoundEvents.PACKED_ICE, SoundEvents.BLUE_ICE,
                    SoundEvents.FROSTED_ICE, SoundEvents.BRITTLE_ICE, SoundEvents.SNOW,
                    SoundEvents.POWDER_SNOW
            };
    private static int tabIceIdx = 0;

    private ClientCompat() {
    }

    public static void playTabClickSound() {
        Minecraft mc = Minecraft.getInstance();
        int idx = tabIceIdx++ % TAB_ICE.length;
        float pitch = 0.9F + (idx % 3) * 0.1F;
        TAB_ICE[idx].breakSound().ifPresent(holder ->
                mc.getSoundManager().play(SimpleSoundInstance.forUI(holder, 0.55F, pitch)));
    }

    public static void playHubBreakSound() {
        SoundEvents.BLUE_ICE.breakSound().ifPresent(holder ->
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(holder, 0.9F, 0.9F)));
    }

    public static void registerLevelFeatures() {
        com.smartanimals.client.render.MobAlertRenderer3D.register();
    }
}
