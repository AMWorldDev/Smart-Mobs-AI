package com.smartanimals.network;

import com.smartanimals.client.SmartMobsHud;
import com.smartanimals.client.history.MessageHistoryManager;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayDeque;
import java.util.Deque;

@Environment(EnvType.CLIENT)
public final class DiscoveryClient {

    private static final Deque<DiscoveryS2C.DiscoveryPayload> PENDING = new ArrayDeque<>();

    private DiscoveryClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                DiscoveryS2C.DiscoveryPayload.TYPE,
                (payload, context) -> context.client().execute(() -> store(payload))
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) {
                PENDING.clear();
                return;
            }
            if (PENDING.isEmpty() || MessageHistoryManager.get().currentArchiveId() == null) {
                return;
            }
            while (!PENDING.isEmpty()) {
                store(PENDING.poll());
            }
        });
    }

    private static void store(DiscoveryS2C.DiscoveryPayload payload) {
        MessageHistoryManager manager = MessageHistoryManager.get();
        boolean added = manager.addDiscovery(
                payload.mechanicId(), payload.mobId(), payload.cause());
        if (added) {
            showDiscoveryToast(payload.mechanicId(), payload.mobId());
        }
        if (!added && manager.currentArchiveId() == null) {
            PENDING.add(payload);
        }
    }

    private static void showDiscoveryToast(String mechanicId, String mobId) {
        SmartMobsHud.show(
                Component.translatable("message.smartmobs.new_mechanic_toast"),
                spawnEggFor(mobId));
    }

    private static ItemStack spawnEggFor(String mobId) {
        try {
            if (mobId == null || mobId.isEmpty()) {
                return ItemStack.EMPTY;
            }
            var holder = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(mobId));
            if (holder.isEmpty()) {
                return ItemStack.EMPTY;
            }
            EntityType<?> type = ((Holder.Reference<EntityType<?>>) holder.get()).value();
            return SpawnEggItem.byId(type)
                    .map(egg -> new ItemStack(egg.value()))
                    .orElse(ItemStack.EMPTY);
        } catch (Exception ignored) {
            return ItemStack.EMPTY;
        }
    }
}
