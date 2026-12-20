package com.smartanimals.mechanics;

import com.smartanimals.network.DiscoveryS2C;
import com.smartanimals.network.MechanicsStateS2C;
import com.smartanimals.util.GameplayTips;
import com.smartanimals.util.MessageHelper;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Mechanics {

    private static final double WITNESS_RADIUS = 24.0D;

    private static final long THREAT_TTL_TICKS = 200L;

    private static final boolean[] EFFECTIVE = new boolean[Mechanic.count()];

    private static volatile boolean goldPickup;

    private static final Map<UUID, Threat> THREATS = new ConcurrentHashMap<>();

    static {
        Arrays.fill(EFFECTIVE, true);
    }

    private Mechanics() {
    }

    private record Threat(UUID mob, Mechanic mechanic, long time) {
    }

    public static void register() {

        ServerLifecycleEvents.SERVER_STARTING.register(server -> MechanicStore.preload());
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Difficulty.reload();
            refresh(server.overworld());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            MechanicStore.flush();
            THREATS.clear();
            Arrays.fill(EFFECTIVE, true);
            goldPickup = false;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> MechanicsStateS2C.send(handler.getPlayer())));
        ServerLivingEntityEvents.AFTER_DEATH.register(Mechanics::onDeath);
    }

    public static boolean enabled(Mechanic mechanic) {
        return mechanic != null && EFFECTIVE[mechanic.ordinal()];
    }

    public static void refresh(ServerLevel level) {
        MechanicWorldData world = MechanicWorldData.get(level);
        Map<String, Boolean> global = MechanicStore.globalAll();
        boolean locked = Difficulty.mechanicsLocked();
        for (Mechanic mechanic : Mechanic.all()) {
            if (!mechanic.switchable() || locked) {
                EFFECTIVE[mechanic.ordinal()] = true;
                continue;
            }
            Boolean override = world.override(mechanic.id());
            EFFECTIVE[mechanic.ordinal()] = override != null
                    ? override
                    : global.getOrDefault(mechanic.id(), Boolean.TRUE);
        }
        Boolean worldGold = world.vanillaGoldPickup();
        goldPickup = worldGold != null ? worldGold : MechanicStore.vanillaGoldPickup();
    }

    public static void set(ServerLevel level, Mechanic mechanic, boolean worldScope, boolean value) {
        if (mechanic == null || !mechanic.switchable()) {
            return;
        }
        if (worldScope) {
            MechanicWorldData.get(level).setOverride(mechanic.id(), value);
        } else {
            MechanicStore.setGlobal(mechanic.id(), value);
        }
        refresh(level);
        if (worldScope) {
            persistWorld(level);
        }
    }

    public static boolean vanillaGoldPickup() {
        return goldPickup;
    }

    public static void setVanillaGoldPickup(ServerLevel level, boolean worldScope, boolean value) {
        if (worldScope) {
            MechanicWorldData.get(level).setVanillaGoldPickup(value);
        } else {
            MechanicStore.setVanillaGoldPickup(value);
        }
        refresh(level);
        if (worldScope) {
            persistWorld(level);
        }
    }

    private static void persistWorld(ServerLevel level) {
        level.getServer().overworld().getDataStorage().saveAndJoin();
    }

    public static boolean isDiscovered(ServerPlayer player, Mechanic mechanic) {
        return player != null && mechanic != null
                && MechanicStore.isDiscovered(player.getUUID(), mechanic.id());
    }

    public static boolean isWorldOwner(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        var server = player.level().getServer();
        if (server == null) {
            return false;
        }
        if (server.isSingleplayerOwner(
                new net.minecraft.server.players.NameAndId(player.getUUID(), player.getScoreboardName()))) {
            return true;
        }
        return player.permissions()
                .hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean canSwitch(ServerPlayer player, Mechanic mechanic) {
        if (player == null || mechanic == null || !mechanic.switchable()) {
            return false;
        }
        if (!isWorldOwner(player)) {
            return false;
        }
        if (Difficulty.mechanicsLocked()) {
            return false;
        }
        if (!isDiscovered(player, mechanic)) {
            return false;
        }
        return mechanic.kind() != Mechanic.Kind.LETHAL
                || MechanicStore.isDeathUnlocked(player.getUUID(), mechanic.id());
    }

    public static void witness(Entity mob, Mechanic mechanic) {
        if (mob == null || mechanic == null || mob.level().isClientSide()) {
            return;
        }
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        double reach = WITNESS_RADIUS * WITNESS_RADIUS;
        String mobId = GameplayTips.mobIdOf(mob);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(mob) <= reach) {
                discover(player, mechanic, mobId, "witness");
            }
        }
    }

    public static boolean discover(ServerPlayer player, Mechanic mechanic) {
        return discover(player, mechanic, "", "witness");
    }

    public static boolean discover(ServerPlayer player, Mechanic mechanic, String mobId, String cause) {
        if (player == null || mechanic == null) {
            return false;
        }
        UUID uuid = player.getUUID();
        boolean newDiscovery = MechanicStore.discover(uuid, mechanic.id());
        boolean newNotice = MechanicStore.markAnnounced(uuid, mechanic.id());
        if (!newDiscovery && !newNotice) {
            return false;
        }
        MechanicsStateS2C.send(player);
        if (newDiscovery) {
            DiscoveryS2C.send(player, mechanic.id(), mobId, cause);
        }
        if (newNotice) {
            announce(player, mechanic, "message.smartmobs.mechanic_found");
            return true;
        }
        return false;
    }

    public static void threat(ServerPlayer player, Entity mob, Mechanic mechanic) {
        if (player == null || mob == null || mechanic == null) {
            return;
        }
        long now = player.level().getGameTime();
        Threat previous = THREATS.get(player.getUUID());
        if (previous != null && previous.mechanic() == mechanic
                && previous.mob().equals(mob.getUUID())
                && now - previous.time() < 20L) {
            return;
        }
        THREATS.put(player.getUUID(), new Threat(mob.getUUID(), mechanic, now));
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        Entity killer = source.getEntity();
        if (killer == null) {
            return;
        }
        Mechanic mechanic = attribute(player, killer);
        if (mechanic == null || mechanic.kind() != Mechanic.Kind.LETHAL) {
            return;
        }
        UUID uuid = player.getUUID();
        boolean paid = MechanicStore.unlockByDeath(uuid, mechanic.id());
        boolean found = MechanicStore.discover(uuid, mechanic.id());
        boolean noticed = MechanicStore.markAnnounced(uuid, mechanic.id());
        if (!paid && !found && !noticed) {
            return;
        }
        MechanicsStateS2C.send(player);
        if (found) {
            DiscoveryS2C.send(player, mechanic.id(), GameplayTips.mobIdOf(killer), "death");
        }
        if (paid) {
            announce(player, mechanic, "message.smartmobs.mechanic_death_unlock");
        } else if (noticed) {
            announce(player, mechanic, "message.smartmobs.mechanic_found");
        }
    }

    private static Mechanic attribute(ServerPlayer player, Entity killer) {
        Threat threat = THREATS.get(player.getUUID());
        if (threat != null && threat.mob().equals(killer.getUUID())
                && player.level().getGameTime() - threat.time() <= THREAT_TTL_TICKS) {
            return threat.mechanic();
        }
        if (killer instanceof Zombie zombie) {
            var hand = zombie.getMainHandItem();
            if (hand.is(Items.MACE)) {
                return Mechanic.ZOMBIE_MACE;
            }
            if (hand.is(ItemTags.AXES)) {
                return Mechanic.ZOMBIE_AXE;
            }
            if (hand.is(ItemTags.SWORDS)) {
                return Mechanic.ZOMBIE_SWORD;
            }
            return Mechanic.ZOMBIE_GROUP_ATTACK;
        }
        if (killer instanceof Piglin) {
            return null;
        }
        if (killer instanceof Warden) {
            return Mechanic.WARDEN_RAGE;
        }
        if (killer instanceof Blaze) {
            return Mechanic.BLAZE_COMBAT;
        }
        return null;
    }

    private static void announce(ServerPlayer player, Mechanic mechanic, String key) {
        if (!MessageHelper.areMessagesEnabled(player)) {
            return;
        }
        MessageHelper.sendActionBarWithColorForce(
                player,
                Component.literal(MessageHelper.MECHANIC_NOTICE_MARKER)
                        .append(Component.translatable(
                                key, Component.translatable(mechanic.titleKey()))),
                mechanic.accent());
    }
}