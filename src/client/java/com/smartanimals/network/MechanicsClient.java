package com.smartanimals.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.smartanimals.mechanics.Difficulty;
import com.smartanimals.mechanics.MechanicStore;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public final class MechanicsClient {

    private static final Set<String> DISCOVERED = new CopyOnWriteArraySet<>();
    private static final Set<String> DEATH_UNLOCKED = new CopyOnWriteArraySet<>();
    private static final Map<String, Boolean> WORLD = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> GLOBAL = new ConcurrentHashMap<>();

    private static volatile boolean goldPickup;

    private static volatile String difficultyPreset = "normal";
    private static volatile double difficultyEase = 1.0D;

    private static volatile boolean canEdit = true;

    private static volatile long REVISION = 0L;

    private MechanicsClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
                MechanicsStateS2C.MechanicsStatePayload.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> {
                    replace(DISCOVERED, payload.discovered());
                    replace(DEATH_UNLOCKED, payload.deathUnlocked());
                    replace(WORLD, payload.worldOn(), payload.worldOff());
                    replace(GLOBAL, payload.globalOn(), payload.globalOff());
                    goldPickup = payload.goldPickup();
                    difficultyPreset = payload.difficultyPreset();
                    difficultyEase = payload.difficultyEase();
                    canEdit = payload.canEdit();
                    REVISION++;
                }));
    }

    private static void replace(Set<String> target, List<String> values) {
        target.clear();
        if (values != null) {
            target.addAll(values);
        }
    }

    private static void replace(Map<String, Boolean> target, List<String> on, List<String> off) {
        target.clear();
        if (on != null) {
            for (String id : on) {
                target.put(id, Boolean.TRUE);
            }
        }
        if (off != null) {
            for (String id : off) {
                target.put(id, Boolean.FALSE);
            }
        }
    }

    public static void request() {
        if (!ClientPlayNetworking.canSend(GetMechanicsC2S.GetMechanicsPayload.TYPE)) {

            GLOBAL.clear();
            GLOBAL.putAll(MechanicStore.globalAll());
            difficultyPreset = MechanicStore.difficultyPreset();
            difficultyEase = MechanicStore.difficultyEase();
            canEdit = true;
            return;
        }
        ClientPlayNetworking.send(new GetMechanicsC2S.GetMechanicsPayload());
    }

    public static void set(String mechanicId, boolean worldScope, boolean enabled) {
        if (!ClientPlayNetworking.canSend(SetMechanicC2S.SetMechanicPayload.TYPE)) {

            GLOBAL.put(mechanicId, enabled);
            MechanicStore.setGlobal(mechanicId, enabled);
            return;
        }

        (worldScope ? WORLD : GLOBAL).put(mechanicId, enabled);
        ClientPlayNetworking.send(new SetMechanicC2S.SetMechanicPayload(mechanicId, worldScope, enabled));
    }

    public static long revision() {
        return REVISION;
    }

    public static boolean isDiscovered(String mechanicId) {
        return mechanicId != null && DISCOVERED.contains(mechanicId);
    }

    public static boolean isDeathUnlocked(String mechanicId) {
        return mechanicId != null && DEATH_UNLOCKED.contains(mechanicId);
    }

    public static boolean goldPickup() {
        return goldPickup;
    }

    public static void setGoldPickup(boolean worldScope, boolean enabled) {
        if (!ClientPlayNetworking.canSend(SetGoldPickupC2S.SetGoldPickupPayload.TYPE)) {
            return;
        }
        goldPickup = enabled;
        ClientPlayNetworking.send(new SetGoldPickupC2S.SetGoldPickupPayload(worldScope, enabled));
    }

    public static String difficultyPreset() {
        return difficultyPreset;
    }

    public static double difficultyEase() {
        return difficultyEase;
    }

    public static boolean canEdit() {
        return canEdit;
    }

    public static boolean mechanicsLocked() {
        Difficulty.Preset preset = Difficulty.Preset.byId(difficultyPreset());
        return preset != null && preset.mechanicsLocked();
    }

    public static boolean easeAdjustable() {
        Difficulty.Preset preset = Difficulty.Preset.byId(difficultyPreset());
        return preset != null && preset.easeAdjustable();
    }

    public static void previewDifficulty(String preset, double ease) {
        Difficulty.Preset next = Difficulty.Preset.byId(preset);
        if (next == null) {
            return;
        }
        difficultyPreset = next.id();
        difficultyEase = next.easeAdjustable() ? Difficulty.clamp(ease) : next.defaultEase();
    }

    public static void setDifficulty(String preset, double ease) {
        Difficulty.Preset next = Difficulty.Preset.byId(preset);
        if (next == null) {
            return;
        }
        double value = next.easeAdjustable() ? Difficulty.clamp(ease) : next.defaultEase();
        difficultyPreset = next.id();
        difficultyEase = value;
        if (ClientPlayNetworking.canSend(SetDifficultyC2S.SetDifficultyPayload.TYPE)) {
            ClientPlayNetworking.send(new SetDifficultyC2S.SetDifficultyPayload(next.id(), value));
        } else {
            Difficulty.set(next, value);
        }
    }

    public static boolean connected() {
        return ClientPlayNetworking.canSend(GetMechanicsC2S.GetMechanicsPayload.TYPE);
    }

    public static int discoveredCount() {
        return DISCOVERED.size();
    }

    public static int deathUnlockedCount() {
        return DEATH_UNLOCKED.size();
    }

    public static Boolean layerValue(String mechanicId, boolean worldScope) {
        return (worldScope ? WORLD : GLOBAL).get(mechanicId);
    }

    public static boolean effective(String mechanicId, boolean worldScope) {
        Boolean value = layerValue(mechanicId, worldScope);
        if (value != null) {
            return value;
        }
        if (worldScope) {
            Boolean fallback = GLOBAL.get(mechanicId);
            return fallback == null || fallback;
        }
        return true;
    }
}