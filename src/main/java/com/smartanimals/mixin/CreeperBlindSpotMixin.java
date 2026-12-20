package com.smartanimals.mixin;

import com.smartanimals.config.PanicConfig;
import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.util.GameplayTips;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class CreeperBlindSpotMixin {

    private static final int SMARTANIMALS$REPATH_INTERVAL = 10;

    private static final String TAG_BLIND_SPOT = "SmartMobsBlindSpotCreeper";
    private static final String TAG_LEGACY_TYPE = "SmartMobsCreeperType";

    @Unique
    private boolean smartAnimals$blindSpotCreeper;

    @Unique
    private boolean smartAnimals$blindSpotRolled;

    @Unique
    private boolean smartAnimals$blindSpotMet;

    @Unique
    private int smartAnimals$blindSpotRepathCooldown;

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void smartAnimals$rollBlindSpot(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnReason,
            SpawnGroupData spawnData,
            CallbackInfoReturnable<SpawnGroupData> cir
    ) {
        if (!(((Object) this) instanceof Creeper creeper)
                || spawnReason != EntitySpawnReason.NATURAL
                || smartAnimals$blindSpotRolled) {
            return;
        }
        smartAnimals$blindSpotRolled = true;
        smartAnimals$blindSpotCreeper =
                creeper.getRandom().nextDouble() < PanicConfig.CREEPER_BLIND_SPOT_CHANCE;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$saveBlindSpot(ValueOutput output, CallbackInfo ci) {
        if (((Object) this) instanceof Creeper && smartAnimals$blindSpotRolled) {
            output.putInt(TAG_BLIND_SPOT, smartAnimals$blindSpotCreeper ? 1 : 0);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void smartAnimals$readBlindSpot(ValueInput input, CallbackInfo ci) {
        if (!(((Object) this) instanceof Creeper)) {
            return;
        }
        int stored = input.getIntOr(TAG_BLIND_SPOT, -1);
        if (stored >= 0) {
            smartAnimals$blindSpotRolled = true;
            smartAnimals$blindSpotCreeper = stored == 1;
            return;
        }
        if ("STEALTH".equals(input.getStringOr(TAG_LEGACY_TYPE, ""))) {
            smartAnimals$blindSpotRolled = true;
            smartAnimals$blindSpotCreeper = true;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void smartAnimals$blindSpotTick(CallbackInfo ci) {
        if (!(((Object) this) instanceof Creeper creeper) || !smartAnimals$blindSpotCreeper) {
            return;
        }

        if (smartAnimals$blindSpotRepathCooldown > 0) {
            smartAnimals$blindSpotRepathCooldown--;
        }

        if (!Mechanics.enabled(Mechanic.CREEPER_BLIND_SPOT)) {
            smartAnimals$blindSpotCreeper = false;
            return;
        }

        if (!(creeper.getTarget() instanceof Player player) || !player.isAlive()) {
            return;
        }

        double rangeSqr = PanicConfig.CREEPER_BLIND_SPOT_RANGE * PanicConfig.CREEPER_BLIND_SPOT_RANGE;
        if (creeper.distanceToSqr(player) > rangeSqr) {
            return;
        }

        var look = player.getViewVector(1.0F).normalize();
        var toCreeper = creeper.position().subtract(player.position()).normalize();
        double dot = look.dot(toCreeper);

        if (dot < PanicConfig.CREEPER_LOOK_THRESHOLD) {
            if (smartAnimals$blindSpotRepathCooldown == 0) {
                creeper.getNavigation().moveTo(player, PanicConfig.CREEPER_BOOST_SPEED);
                smartAnimals$blindSpotRepathCooldown = SMARTANIMALS$REPATH_INTERVAL;
            }

            if (player instanceof ServerPlayer serverPlayer) {
                Mechanics.threat(serverPlayer, creeper, Mechanic.CREEPER_BLIND_SPOT);
                if (!smartAnimals$blindSpotMet) {
                    smartAnimals$blindSpotMet = true;
                    Mechanics.witness(creeper, Mechanic.CREEPER_BLIND_SPOT);
                    GameplayTips.fire(serverPlayer, "tip.smartmobs.creeper_blind_spot", creeper);
                }
            }
        }
    }
}
