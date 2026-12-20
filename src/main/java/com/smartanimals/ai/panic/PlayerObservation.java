package com.smartanimals.ai.panic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

public final class PlayerObservation {

    private final ServerPlayer player;
    private final PlayerActivityTracker activity;
    private final PlayerIntentDetection intent;

    private long lastSeenTick;
    private boolean armed;
    private Item lastMain;
    private Item lastOff;

    private float lastYaw = Float.NaN;
    private float lastPitch = Float.NaN;
    private double lookX;
    private double lookY;
    private double lookZ;
    private double eyeX;
    private double eyeY;
    private double eyeZ;

    PlayerObservation(ServerPlayer player, long nowTick,
                      PlayerActivityTracker.Params activityParams, int intentCapacity) {
        this.player = player;
        this.activity = new PlayerActivityTracker(activityParams, nowTick);
        this.intent = new PlayerIntentDetection(intentCapacity);
    }

    void sample(long nowTick, PanicManager manager) {
        lastSeenTick = nowTick;
        boolean containerOpen = player.containerMenu != player.inventoryMenu;
        activity.tick(nowTick, player.getX(), player.getY(), player.getZ(), containerOpen);
        intent.addSample(nowTick, player.getX(), player.getY(), player.getZ());

        Item main = player.getMainHandItem().getItem();
        Item off = player.getOffhandItem().getItem();
        if (main != lastMain || off != lastOff) {
            lastMain = main;
            lastOff = off;
            activity.markAction(nowTick, "held_item");
        }
        armed = !manager.threatItem(player).isEmpty();
        sampleLook();
    }

    private void sampleLook() {
        eyeX = player.getX();
        eyeY = player.getY() + player.getEyeHeight();
        eyeZ = player.getZ();
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        if (yaw == lastYaw && pitch == lastPitch) {
            return;
        }
        lastYaw = yaw;
        lastPitch = pitch;
        double pitchRad = pitch * Mth.DEG_TO_RAD;
        double yawRad = -yaw * Mth.DEG_TO_RAD;
        double cosYaw = Math.cos(yawRad);
        double sinYaw = Math.sin(yawRad);
        double cosPitch = Math.cos(pitchRad);
        lookX = sinYaw * cosPitch;
        lookY = -Math.sin(pitchRad);
        lookZ = cosYaw * cosPitch;
    }

    public double lookDotTo(double x, double y, double z) {
        double dx = x - eyeX;
        double dy = y - eyeY;
        double dz = z - eyeZ;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-4D) {
            return 1.0D;
        }
        return (dx * lookX + dy * lookY + dz * lookZ) / length;
    }

    public boolean groupOutsideCone(double cx, double cy, double cz, double radius) {
        double dx = cx - eyeX;
        double dy = cy - eyeY;
        double dz = cz - eyeZ;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq < 2.0D * radius * radius) {
            return false;
        }
        return dx * lookX + dy * lookY + dz * lookZ < 0.0D;
    }

    public ServerPlayer player() {
        return player;
    }

    public PlayerActivityTracker activity() {
        return activity;
    }

    public PlayerIntentDetection intent() {
        return intent;
    }

    public PlayerActivityState state() {
        return activity.state();
    }

    public boolean armed() {
        return armed;
    }

    long lastSeenTick() {
        return lastSeenTick;
    }
}