package com.smartanimals.mixin;

import com.smartanimals.ai.TrapdoorAwarenessAccess;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Mob.class)
public abstract class TrapdoorAwarenessMobMixin implements TrapdoorAwarenessAccess {
    @Unique
    private boolean smartAnimals$trapdoorAwarenessInitialized;
    @Unique
    private boolean smartAnimals$trapdoorAware;
    @Unique
    private int smartAnimals$trapdoorAwarenessRollVersion;

    @Override
    public boolean smartAnimals$isTrapdoorAwarenessInitialized() {
        return smartAnimals$trapdoorAwarenessInitialized;
    }

    @Override
    public boolean smartAnimals$hasTrapdoorAwareness() {
        return smartAnimals$trapdoorAware;
    }

    @Override
    public void smartAnimals$setTrapdoorAwareness(boolean initialized, boolean aware) {
        smartAnimals$trapdoorAwarenessInitialized = initialized;
        smartAnimals$trapdoorAware = aware;
    }

    @Override
    public int smartAnimals$getTrapdoorAwarenessRollVersion() {
        return smartAnimals$trapdoorAwarenessRollVersion;
    }

    @Override
    public void smartAnimals$setTrapdoorAwarenessRollVersion(int version) {
        smartAnimals$trapdoorAwarenessRollVersion = version;
    }
}
