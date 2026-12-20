package com.smartanimals.client.mixin;

import com.smartanimals.client.render.BreezeRenderStateAccess;
import com.smartanimals.entity.BreezeState;
import net.minecraft.world.entity.monster.breeze.Breeze;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Breeze.class)
public class BreezeClingGestureMixin {

    private static final int PULL_UP_TICKS = 10;

    private static final int SNAP_BACK_TICKS = 12;

    private int smartAnimals$previousClimbMode;

    private int smartAnimals$pullUpEndTick = -1;

    private int smartAnimals$snapBackEndTick = -1;

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$animateClimb(CallbackInfo ci) {
        Breeze self = (Breeze) (Object) this;

        if (!self.level().isClientSide()) {
            return;
        }

        int climbMode = BreezeState.getClimbMode(self);
        if (climbMode != this.smartAnimals$previousClimbMode) {
            this.smartAnimals$previousClimbMode = climbMode;
            this.smartAnimals$onClimbModeChanged(self, climbMode);
        }

        if (this.smartAnimals$pullUpEndTick >= 0
                && self.tickCount >= this.smartAnimals$pullUpEndTick) {
            this.smartAnimals$pullUpEndTick = -1;
            self.slide.stop();
            self.slideBack.start(self.tickCount);
            this.smartAnimals$snapBackEndTick = self.tickCount + SNAP_BACK_TICKS;
        }

        if (this.smartAnimals$snapBackEndTick >= 0
                && self.tickCount >= this.smartAnimals$snapBackEndTick) {
            this.smartAnimals$snapBackEndTick = -1;
            self.slideBack.stop();
        }
    }

    private void smartAnimals$onClimbModeChanged(Breeze self, int climbMode) {
        this.smartAnimals$pullUpEndTick = -1;
        this.smartAnimals$snapBackEndTick = -1;
        self.slide.stop();
        self.slideBack.stop();
        self.longJump.stop();

        if (climbMode == BreezeRenderStateAccess.SURFACE_WALL
                || climbMode == BreezeRenderStateAccess.SURFACE_CEILING) {
            self.slide.start(self.tickCount);
            this.smartAnimals$pullUpEndTick = self.tickCount + PULL_UP_TICKS;
            return;
        }

        if (climbMode == BreezeRenderStateAccess.SURFACE_JUMP_OFF) {
            self.longJump.start(self.tickCount);
        }
    }
}
