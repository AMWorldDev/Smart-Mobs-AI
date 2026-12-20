package com.smartanimals.mechanics;

import com.smartanimals.entity.ChickenScareState;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ChickenScareSystem {

    private static final Logger LOGGER = LogManager.getLogger("SmartAnimals");

    private static final int COOLDOWN_TICKS = 600;
    private static final int COOLDOWN_JITTER = 200;

    private static final int FIRST_SCARE_SPREAD = 100;

    private ChickenScareSystem() {
    }

    public static boolean isActive(Chicken chicken) {
        return ChickenScareState.isActive(chicken);
    }

    public static void tryScare(Chicken chicken, LivingEntity threat) {
        if (!(chicken.level() instanceof ServerLevel)
                || chicken.isBaby()
                || threat == null
                || !Mechanics.enabled(Mechanic.SHEEP_SCARE)
                || !ChickenScareState.cooldownReady(chicken)
                || isActive(chicken)
                || !facesThreat(chicken, threat)) {
            return;
        }
        RandomSource random = chicken.getRandom();
        ChickenScareState.startScare(
                chicken, COOLDOWN_TICKS + random.nextInt(COOLDOWN_JITTER));
        chicken.getNavigation().stop();
        LOGGER.info("[ChickenScare] scare started for chicken #{}", chicken.getId());
    }

    public static void tick(Chicken chicken) {
        if (!(chicken.level() instanceof ServerLevel)) {
            return;
        }
        if (ChickenScareState.cooldownUntil(chicken) < 0) {
            ChickenScareState.setCooldownUntil(chicken,
                    (int) (chicken.level().getGameTime()
                            + chicken.getRandom().nextInt(FIRST_SCARE_SPREAD)));
        }
        int start = ChickenScareState.scareStart(chicken);
        if (start < 0) {
            return;
        }
        long age = chicken.level().getGameTime() - start;
        if (age >= ChickenScareState.ANIM_TICKS) {
            ChickenScareState.clearScare(chicken);
            return;
        }
        chicken.getNavigation().stop();
    }

    private static boolean facesThreat(Chicken chicken, LivingEntity threat) {
        double dx = threat.getX() - chicken.getX();
        double dz = threat.getZ() - chicken.getZ();
        double distSq = dx * dx + dz * dz;
        if (distSq < 1.0E-4) {
            return true;
        }
        double inv = 1.0 / Math.sqrt(distSq);
        double dirX = dx * inv;
        double dirZ = dz * inv;
        double yawRad = Math.toRadians(chicken.getYRot());
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        return forwardX * dirX + forwardZ * dirZ > 0.1;
    }
}
