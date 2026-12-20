package com.smartanimals.mixin;

import com.smartanimals.entity.SlimeStickyState;
import com.smartanimals.mechanics.SlimeStickySystem;

import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCubeMob.class)
public abstract class SlimeStickyMixin {

    private static final String KEY_PHASE = "sa_sticky_phase";
    private static final String KEY_AGE = "sa_sticky_age";
    private static final String KEY_COOLDOWN = "sa_sticky_cooldown";
    private static final String KEY_TRAP_TICKS = "sa_sticky_trap_ticks";

    @Inject(method = "tick", at = @At("TAIL"))
    private void smartAnimals$stickyTick(CallbackInfo ci) {
        if ((Object) this instanceof Slime slime) {
            SlimeStickySystem.tick(slime);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$stickySave(ValueOutput output, CallbackInfo ci) {
        if ((Object) this instanceof Slime slime) {
            output.putInt(KEY_PHASE, SlimeStickyState.phase(slime));
            output.putInt(KEY_AGE, SlimeStickyState.age(slime));
            output.putInt(KEY_COOLDOWN, SlimeStickyState.cooldown(slime));
            output.putInt(KEY_TRAP_TICKS, SlimeStickyState.trapTicks(slime));
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$stickyLoad(ValueInput input, CallbackInfo ci) {
        if (!((Object) this instanceof Slime slime)) {
            return;
        }
        SlimeStickyState.set(slime,
                input.getIntOr(KEY_PHASE, SlimeStickyState.NONE),
                input.getIntOr(KEY_AGE, 0));
        SlimeStickyState.setCooldown(slime, input.getIntOr(KEY_COOLDOWN, 0));
        SlimeStickyState.setTrapTicks(slime, input.getIntOr(KEY_TRAP_TICKS, 0));

    }
}
