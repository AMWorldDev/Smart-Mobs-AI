package com.smartanimals.mixin;

import com.smartanimals.ai.TrapdoorAwareness;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.jspecify.annotations.Nullable;

@Mixin(PathNavigation.class)
public abstract class TrapdoorPathNavigationMixin {
    @Shadow
    @Final
    protected Mob mob;

    @Shadow
    public abstract void stop();

    @Shadow
    public abstract @Nullable Path getPath();

    @Inject(method = "moveTo(Lnet/minecraft/world/level/pathfinder/Path;D)Z", at = @At("HEAD"), cancellable = true)
    private void smartAnimals$rejectPathThroughOpenTrapdoor(
            @Nullable Path newPath, double speedModifier, CallbackInfoReturnable<Boolean> cir) {
        if (newPath != null
                && TrapdoorAwareness.hasAwareness(mob)
                && TrapdoorAwareness.pathCrossesOpenTrapdoor(mob.level(), mob, newPath)) {
            stop();
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void smartAnimals$stopUnsafeActivePath(CallbackInfo ci) {
        Path path = getPath();
        if (path != null
                && TrapdoorAwareness.hasAwareness(mob)
                && TrapdoorAwareness.nextPathNodesCrossOpenTrapdoor(mob.level(), mob, path, 4)) {
            stop();
        }
    }
}
