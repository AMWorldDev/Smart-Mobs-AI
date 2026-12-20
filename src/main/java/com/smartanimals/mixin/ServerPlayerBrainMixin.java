package com.smartanimals.mixin;

import com.smartanimals.ai.PiglinTrust;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerBrainMixin {
   @Inject(method = "tick", at = @At("TAIL"))
   private void smartAnimals$tickPiglinTrustBrain(CallbackInfo ci) {
      PiglinTrust.tickPlayerTasks((ServerPlayer)(Object)this);
   }
}
