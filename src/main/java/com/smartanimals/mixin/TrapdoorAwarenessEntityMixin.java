package com.smartanimals.mixin;

import com.smartanimals.ai.TrapdoorAwareness;
import com.smartanimals.ai.TrapdoorAwarenessAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class TrapdoorAwarenessEntityMixin {
    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void smartAnimals$saveTrapdoorAwareness(ValueOutput output, CallbackInfo ci) {
        if ((Object) this instanceof TrapdoorAwarenessAccess access
                && access.smartAnimals$isTrapdoorAwarenessInitialized()) {
            output.putBoolean(TrapdoorAwareness.INITIALIZED_TAG, true);
            output.putBoolean(TrapdoorAwareness.AWARE_TAG, access.smartAnimals$hasTrapdoorAwareness());
            output.putInt(TrapdoorAwareness.ROLL_VERSION_TAG, access.smartAnimals$getTrapdoorAwarenessRollVersion());
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void smartAnimals$loadTrapdoorAwareness(ValueInput input, CallbackInfo ci) {
        if ((Object) this instanceof TrapdoorAwarenessAccess access) {
            boolean initialized = input.getBooleanOr(TrapdoorAwareness.INITIALIZED_TAG, false);
            boolean aware = initialized && input.getBooleanOr(TrapdoorAwareness.AWARE_TAG, false);
            access.smartAnimals$setTrapdoorAwareness(initialized, aware);
            access.smartAnimals$setTrapdoorAwarenessRollVersion(
                    input.getIntOr(TrapdoorAwareness.ROLL_VERSION_TAG, 0)
            );
        }
    }
}
