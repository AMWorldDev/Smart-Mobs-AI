package com.smartanimals.advancement;

import com.smartanimals.ai.PiglinSilentBlade;
import com.smartanimals.item.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FriendOfShadows {
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final double RADIUS_SQR = 25.0D;
    private static final Identifier ADVANCEMENT_ID =
            Identifier.tryBuild("smartanimals", "friend_of_shadows");

    private static FriendOfShadowsTrigger trigger;
    private static final Set<UUID> completed = new HashSet<>();

    private FriendOfShadows() {
    }

    public static void register() {
        trigger = Registry.register(
                BuiltInRegistries.TRIGGER_TYPES,
                Identifier.tryBuild("smartanimals", "friend_of_shadows"),
                new FriendOfShadowsTrigger()
        );
        ServerTickEvents.END_SERVER_TICK.register(FriendOfShadows::tick);

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearCompletedCache());
    }

    static boolean isCompletedCached(UUID playerId) {
        return completed.contains(playerId);
    }

    static void markCompleted(UUID playerId) {
        completed.add(playerId);
    }

    static void clearCompletedCache() {
        completed.clear();
    }

    private static void tick(MinecraftServer server) {
        long gameTime = server.overworld().getGameTime();
        AdvancementHolder advancement = server.getAdvancements().get(ADVANCEMENT_ID);
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID playerId = player.getUUID();
            if (isCompletedCached(playerId)) {
                continue;
            }

            if (((gameTime + player.getId()) % CHECK_INTERVAL_TICKS) != 0L) {
                continue;
            }
            if (player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                markCompleted(playerId);
                continue;
            }
            if (!hasSilentBlade(player)) {
                continue;
            }
            ServerLevel level = (ServerLevel) player.level();
            AABB area = player.getBoundingBox().inflate(5.0D);
            for (Piglin piglin : level.getEntitiesOfClass(Piglin.class, area)) {
                if (piglin.distanceToSqr(player) <= RADIUS_SQR
                        && PiglinSilentBlade.isDarkCityPiglin(piglin)
                        && PiglinSilentBlade.holdsSilentBlade(piglin)) {
                    trigger.trigger(player);

                    if (player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                        markCompleted(playerId);
                    }
                    break;
                }
            }
        }
    }

    public static boolean isAdvancementDone(ServerPlayer player) {
        AdvancementHolder advancement = ((ServerLevel) player.level())
                .getServer().getAdvancements().get(ADVANCEMENT_ID);
        return advancement != null
                && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    static boolean hasSilentBlade(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SILENT_BLADE)) {
                return true;
            }
        }
        return player.getOffhandItem().is(ModItems.SILENT_BLADE);
    }
}
