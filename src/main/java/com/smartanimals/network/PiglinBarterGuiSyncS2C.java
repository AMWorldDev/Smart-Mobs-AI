package com.smartanimals.network;

import com.smartanimals.ai.PiglinBarterMenu;
import com.smartanimals.mechanics.Mechanics;

import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PiglinBarterGuiSyncS2C {
    private static final Map<UUID, Snapshot> ACTIVE = new HashMap<>();
    public static final int TRADE_SLOT_COUNT = 3;

    private PiglinBarterGuiSyncS2C() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.STREAM_CODEC);
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof Piglin piglin) {
                Snapshot snapshot = ACTIVE.get(piglin.getUUID());
                if (snapshot != null) {
                    send(player, piglin, true, snapshot);
                }
            }
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
            if (entity instanceof Piglin piglin) {
                send(player, piglin, false, null);
            }
        });
    }

    public static void publish(PiglinBarterMenu menu) {
        Piglin piglin = menu.getPiglin();
        if (piglin == null || piglin.level().isClientSide()) {
            return;
        }

        Snapshot next = snapshot(menu);
        UUID piglinId = piglin.getUUID();
        Snapshot previous = ACTIVE.put(piglinId, next);
        if (same(previous, next)) {
            return;
        }

        for (ServerPlayer player : PlayerLookup.tracking(piglin)) {
            send(player, piglin, true, next);
        }
    }

    public static void close(Piglin piglin) {
        if (piglin == null || piglin.level().isClientSide()) {
            return;
        }

        ACTIVE.remove(piglin.getUUID());
        for (ServerPlayer player : PlayerLookup.tracking(piglin)) {
            send(player, piglin, false, null);
        }
    }

    private static Snapshot snapshot(PiglinBarterMenu menu) {
        List<ItemStack> stacks = new ArrayList<>(TRADE_SLOT_COUNT);
        for (int slot = 0; slot < TRADE_SLOT_COUNT; slot++) {
            stacks.add(menu.getSlot(slot).getItem().copy());
        }

        return new Snapshot(
                menu.getCurrentPage(),
                menu.getPageCount(),
                menu.hasTrade(),
                menu.getPrice(),
                menu.getBasePrice(),
                menu.getListPrice(),
                menu.getRarityOrdinal(),
                menu.getRemaining(),
                menu.getPurchaseLimit(),
                menu.getTrustQuarterUnits(),
                menu.getRestockSeconds(),
                menu.isPriceRaised(),
                menu.isDiscountActive(),
                menu.getDiscountPercent(),
                menu.getRefusedReason().ordinal(),
                menu.getReaction().ordinal(),
                Mechanics.vanillaGoldPickup(),
                stacks
        );
    }

    private static boolean same(Snapshot left, Snapshot right) {
        if (left == null
                || left.page() != right.page()
                || left.pageCount() != right.pageCount()
                || left.hasTrade() != right.hasTrade()
                || left.price() != right.price()
                || left.basePrice() != right.basePrice()
                || left.listPrice() != right.listPrice()
                || left.rarity() != right.rarity()
                || left.remaining() != right.remaining()
                || left.limit() != right.limit()
                || left.trustQuarterUnits() != right.trustQuarterUnits()
                || left.restockSeconds() != right.restockSeconds()
                || left.priceRaised() != right.priceRaised()
                || left.discountActive() != right.discountActive()
                || left.discountPercent() != right.discountPercent()
                || left.refusedReason() != right.refusedReason()
                || left.reaction() != right.reaction()
                || left.goldPickup() != right.goldPickup()) {
            return false;
        }

        for (int i = 0; i < TRADE_SLOT_COUNT; i++) {
            ItemStack a = left.stacks().get(i);
            ItemStack b = right.stacks().get(i);
            if (a.getCount() != b.getCount() || !ItemStack.isSameItemSameComponents(a, b)) {
                return false;
            }
        }
        return true;
    }

    private static void send(ServerPlayer player, Piglin piglin, boolean visible, Snapshot snapshot) {
        if (ServerPlayNetworking.canSend(player, Payload.TYPE)) {
            ServerPlayNetworking.send(player, new Payload(piglin.getUUID(), visible, snapshot));
        }
    }

    public record Snapshot(
            int page,
            int pageCount,
            boolean hasTrade,
            int price,
            int basePrice,
            int listPrice,
            int rarity,
            int remaining,
            int limit,
            int trustQuarterUnits,
            int restockSeconds,
            boolean priceRaised,
            boolean discountActive,
            int discountPercent,
            int refusedReason,
            int reaction,
            boolean goldPickup,
            List<ItemStack> stacks
    ) {
        public Snapshot {
            if (stacks.size() != TRADE_SLOT_COUNT) {
                throw new IllegalArgumentException("Expected " + TRADE_SLOT_COUNT + " piglin barter stacks");
            }
            stacks = stacks.stream().map(ItemStack::copy).toList();
        }
    }

    public record Payload(UUID piglinUuid, boolean visible, Snapshot snapshot) implements CustomPacketPayload {
        public static final Type<Payload> TYPE =
                new Type<>(Identifier.tryBuild("smartanimals", "piglin_barter_gui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> STREAM_CODEC =
                StreamCodec.ofMember(Payload::write, Payload::new);

        Payload(RegistryFriendlyByteBuf buf) {
            this(
                    buf.readUUID(),
                    buf.readBoolean(),
                    buf.readBoolean() ? readSnapshot(buf) : null
            );
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeUUID(piglinUuid);
            buf.writeBoolean(visible);
            boolean hasSnapshot = visible && snapshot != null;
            buf.writeBoolean(hasSnapshot);
            if (hasSnapshot) {
                writeSnapshot(buf, snapshot);
            }
        }

        @Override
        public Type<Payload> type() {
            return TYPE;
        }

        private static Snapshot readSnapshot(RegistryFriendlyByteBuf buf) {
            int page = buf.readVarInt();
            int pageCount = buf.readVarInt();
            boolean hasTrade = buf.readBoolean();
            int price = buf.readVarInt();
            int basePrice = buf.readVarInt();
            int listPrice = buf.readVarInt();
            int rarity = buf.readVarInt();
            int remaining = buf.readVarInt();
            int limit = buf.readVarInt();
            int trustQuarterUnits = buf.readVarInt();
            int restockSeconds = buf.readVarInt();
            boolean priceRaised = buf.readBoolean();
            boolean discountActive = buf.readBoolean();
            int discountPercent = buf.readVarInt();
            int refusedReason = buf.readVarInt();
            int reaction = buf.readVarInt();
            boolean goldPickup = buf.readBoolean();
            List<ItemStack> stacks = ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf);
            return new Snapshot(
                    page, pageCount, hasTrade, price, basePrice, listPrice, rarity, remaining, limit,
                    trustQuarterUnits, restockSeconds, priceRaised, discountActive,
                    discountPercent, refusedReason, reaction, goldPickup, stacks
            );
        }

        private static void writeSnapshot(RegistryFriendlyByteBuf buf, Snapshot snapshot) {
            buf.writeVarInt(snapshot.page());
            buf.writeVarInt(snapshot.pageCount());
            buf.writeBoolean(snapshot.hasTrade());
            buf.writeVarInt(snapshot.price());
            buf.writeVarInt(snapshot.basePrice());
            buf.writeVarInt(snapshot.listPrice());
            buf.writeVarInt(snapshot.rarity());
            buf.writeVarInt(snapshot.remaining());
            buf.writeVarInt(snapshot.limit());
            buf.writeVarInt(snapshot.trustQuarterUnits());
            buf.writeVarInt(snapshot.restockSeconds());
            buf.writeBoolean(snapshot.priceRaised());
            buf.writeBoolean(snapshot.discountActive());
            buf.writeVarInt(snapshot.discountPercent());
            buf.writeVarInt(snapshot.refusedReason());
            buf.writeVarInt(snapshot.reaction());
            buf.writeBoolean(snapshot.goldPickup());
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, snapshot.stacks());
        }
    }
}
