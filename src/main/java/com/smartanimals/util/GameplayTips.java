package com.smartanimals.util;

import com.smartanimals.network.GameplayTipS2C;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class GameplayTips {

    private static final Map<EntityType<?>, String> MOB_ID_CACHE =
            new ConcurrentHashMap<>();

    private GameplayTips() {
    }

    public static void fire(ServerPlayer player, String tipKey, String mobId) {
        if (player == null || tipKey == null) {
            return;
        }
        boolean mechanicNotice = unlock(player, tipKey);
        if (!SmartMobsMessages.areTipsEnabled(player)) {
            return;
        }
        if (SmartMobsMessages.hasSeenTip(player, tipKey)) {
            return;
        }
        SmartMobsMessages.markTipSeen(player, tipKey);
        GameplayTipS2C.send(player, tipKey, mobId, "", !mechanicNotice);
    }

    public static void fireWeapon(ServerPlayer player, String tipKey, ItemStack weapon) {
        if (player == null || tipKey == null) {
            return;
        }
        boolean mechanicNotice = unlock(player, tipKey);
        if (!SmartMobsMessages.areTipsEnabled(player)) {
            return;
        }
        if (SmartMobsMessages.hasSeenTip(player, tipKey)) {
            return;
        }
        SmartMobsMessages.markTipSeen(player, tipKey);

        String argKey = "";
        if (weapon != null && !weapon.isEmpty()) {
            String desc = weapon.getItem().getDescriptionId();
            if (desc != null && !desc.isEmpty()) {
                argKey = desc;
            }
        }
        GameplayTipS2C.send(player, tipKey, "", argKey, !mechanicNotice);
    }

    private static boolean unlock(ServerPlayer player, String tipKey) {

        if ("tip.smartmobs.piglin_gold".equals(tipKey)) {
            return false;
        }
        return com.smartanimals.mechanics.Mechanics.discover(
                player, com.smartanimals.mechanics.Mechanic.fromTip(tipKey));
    }

    public static void fire(Player player, String tipKey, String mobId) {
        if (player instanceof ServerPlayer serverPlayer) {
            fire(serverPlayer, tipKey, mobId);
        }
    }

    public static void fire(ServerPlayer player, String tipKey, LivingEntity mob) {
        fire(player, tipKey, mobIdOf(mob));
    }

    public static void fire(Player player, String tipKey, LivingEntity mob) {
        fire(player, tipKey, mobIdOf(mob));
    }

    public static String mobIdOf(Entity entity) {
        if (entity == null) {
            return "";
        }
        EntityType<?> type = entity.getType();
        if (type == null) {
            return "";
        }
        return mobIdForType(type);
    }

    static String mobIdForType(EntityType<?> type) {
        return MOB_ID_CACHE.computeIfAbsent(type, t -> {
            Identifier id = EntityType.getKey(t);
            return id == null ? "" : id.toString();
        });
    }

    public static String key(String name) {
        return "tip.smartmobs." + name;
    }
}
