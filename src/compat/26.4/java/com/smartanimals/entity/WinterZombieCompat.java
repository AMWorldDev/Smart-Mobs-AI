package com.smartanimals.entity;

import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Frostbite;
import net.minecraft.world.entity.monster.zombie.Zombie;

public final class WinterZombieCompat {
    private WinterZombieCompat() {
    }

    public static boolean canBecomeWinterZombie(Mob mob) {
        return mob.getType() == EntityTypes.ZOMBIE;
    }

    public static boolean isWinterZombie(Mob mob) {
        return mob instanceof Frostbite;
    }

    public static Mob convertToWinterZombie(Mob mob) {
        if (!(mob instanceof Zombie zombie) || !canBecomeWinterZombie(mob)) {
            return null;
        }

        return zombie.convertTo(
                EntityTypes.FROSTBITE,
                ConversionParams.single(zombie, true, true),
                EntitySpawnReason.CONVERSION,
                ignored -> {}
        );
    }

    public static void revertWinterZombie(Mob mob) {
        if (mob instanceof Frostbite frostbite) {
            Zombie zombie = frostbite.convertTo(
                    EntityTypes.ZOMBIE,
                    ConversionParams.single(frostbite, true, true),
                    EntitySpawnReason.CONVERSION,
                    ignored -> {}
            );
            if (zombie != null) {
                zombie.setTicksFrozen(0);
            }
        }
    }
}
