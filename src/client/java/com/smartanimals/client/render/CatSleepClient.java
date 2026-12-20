package com.smartanimals.client.render;

import com.smartanimals.client.animation.CatSleepAnimations;

import net.minecraft.world.entity.animal.feline.Cat;

import java.util.Map;
import java.util.WeakHashMap;

public final class CatSleepClient {

    private static final Map<Cat, Scene> STATES = new WeakHashMap<>();

    private static final class Scene {

        private long cachedTick = Integer.MIN_VALUE;
        private boolean cachedSceneActive;
        private long startTick = -1L;
        private long wakeTick = -1L;
        private boolean lastPacketActive;
    }

    private CatSleepClient() {
    }

    public static int updatePhase(Cat cat, float partialTick, float[] ageOut) {
        Scene scene = STATES.computeIfAbsent(cat, key -> new Scene());

        long now = cat.tickCount;
        if (scene.cachedTick != now) {
            scene.cachedTick = now;
            boolean packetActive = com.smartanimals.network.CatSleepClient.isActive(cat.getId());

            if (scene.lastPacketActive && !packetActive) {
                scene.startTick = -1L;
                scene.wakeTick = now;
                scene.cachedSceneActive = false;
                scene.lastPacketActive = packetActive;
                return finishWake(cat, partialTick, ageOut, scene, now);
            }
            scene.lastPacketActive = packetActive;

            if (packetActive) {
                scene.wakeTick = -1L;
                if (!isMoving(cat) && scene.startTick < 0L) {
                    scene.startTick = now;
                }
            } else if (scene.startTick >= 0L) {
                scene.startTick = -1L;
                scene.wakeTick = now;
            }
            scene.cachedSceneActive = packetActive;
        }

        if (scene.cachedSceneActive && scene.startTick >= 0L) {

            if (isMoving(cat)
                    && !com.smartanimals.network.CatSleepClient.isActive(cat.getId())) {
                ageOut[0] = 0.0F;
                return CatSleepRenderState.SA_PHASE_NONE;
            }

            float age = ((now - scene.startTick) + partialTick) / 20.0F;
            if (age < CatSleepAnimations.FALL_LENGTH) {
                ageOut[0] = age;
                return CatSleepRenderState.SA_PHASE_FALL_ASLEEP;
            }
            ageOut[0] = (age - CatSleepAnimations.FALL_LENGTH) % CatSleepAnimations.SLEEP_LENGTH;
            return CatSleepRenderState.SA_PHASE_SLEEPING;
        }

        if (scene.wakeTick >= 0L) {
            return finishWake(cat, partialTick, ageOut, scene, now);
        }

        ageOut[0] = 0.0F;
        return CatSleepRenderState.SA_PHASE_NONE;
    }

    private static int finishWake(
            Cat cat, float partialTick, float[] ageOut, Scene scene, long now) {
        float age = ((now - scene.wakeTick) + partialTick) / 20.0F;
        if (age < CatSleepAnimations.WAKE_LENGTH) {
            ageOut[0] = age;
            return CatSleepRenderState.SA_PHASE_WAKE_UP;
        }
        scene.wakeTick = -1L;
        ageOut[0] = 0.0F;
        return CatSleepRenderState.SA_PHASE_NONE;
    }

    private static boolean isMoving(Cat cat) {
        double dx = cat.getDeltaMovement().x;
        double dz = cat.getDeltaMovement().z;
        return dx * dx + dz * dz > 0.0064D;
    }

}
