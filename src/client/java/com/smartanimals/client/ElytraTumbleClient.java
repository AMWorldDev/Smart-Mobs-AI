package com.smartanimals.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class ElytraTumbleClient {

    private static boolean wasFallFlying;
    private static boolean active;
    private static int startTick;
    private static int soundStep;

    private static boolean armed;

    private ElytraTumbleClient() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(ElytraTumbleClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            wasFallFlying = false;
            active = false;
            return;
        }

        boolean flying = player.isFallFlying();
        if (flying && chestElytraNearlyBroken(player)) {
            armed = true;
        }
        if (player.onGround() || player.isInWater()) {
            armed = false;
        }
        if (wasFallFlying
                && !flying
                && !player.onGround()
                && !player.isInWater()
                && armed
                && player.getDeltaMovement().y < -0.05D) {
            active = true;
            startTick = player.tickCount;
            soundStep = 0;
            armed = false;
        }
        wasFallFlying = flying;

        if (!active) {
            return;
        }

        playBreakSounds(client.level, player);

        int age = player.tickCount - startTick;
        if (player.onGround() || player.isInWater() || age > 40) {
            active = false;
        }
    }

    private static void playBreakSounds(ClientLevel level, LocalPlayer player) {
        if (level == null) {
            return;
        }
        int age = player.tickCount - startTick;
        switch (soundStep) {
            case 0 -> {
                if (age >= 2) {
                    level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 1.0F, 1.8F, false);
                    soundStep = 1;
                }
            }
            case 1 -> {
                if (age >= 20) {
                    level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
                    soundStep = 2;
                }
            }
            default -> {
            }
        }
    }

    private static boolean chestElytraNearlyBroken(LocalPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.isDamageableItem()
                && chest.getDamageValue() >= chest.getMaxDamage() - 1;
    }
}
