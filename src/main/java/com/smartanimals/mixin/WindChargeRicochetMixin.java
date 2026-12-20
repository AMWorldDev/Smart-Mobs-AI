package com.smartanimals.mixin;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWindCharge.class)
public class WindChargeRicochetMixin {

    private int smartAnimals$bounces;

    @Inject(
            method = "onHit",
            at = @At("HEAD"),
            cancellable = true
    )
    private void smartAnimals$bounce(HitResult hit, CallbackInfo ci) {
        AbstractWindCharge self = (AbstractWindCharge) (Object) this;

        if (self.level().isClientSide()) {
            return;
        }

        Entity owner = self.getOwner();
        if (owner instanceof Breeze breeze && BreezeState.isDecoy(breeze)) {

            if (hit.getType() == HitResult.Type.BLOCK && self.level() instanceof ServerLevel level) {
                level.sendParticles(
                        ParticleTypes.POOF,
                        self.getX(),
                        self.getY(),
                        self.getZ(),
                        10,
                        0.2D,
                        0.2D,
                        0.2D,
                        0.02D
                );
            }
            self.discard();
            ci.cancel();
            return;
        }

        if (owner instanceof Zombie zombie
                && zombie.entityTags().contains("smartmobs.zombie.mace")) {
            return;
        }

        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        if (this.smartAnimals$bounces >= BreezeConfig.WIND_CHARGE_MAX_BOUNCES) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.WIND_CHARGE_RICOCHET)) {
            return;
        }

        BlockHitResult block = (BlockHitResult) hit;
        Vec3 motion = self.getDeltaMovement();
        Direction.Axis axis = block.getDirection().getAxis();

        if (axis == Direction.Axis.Y
                && Math.hypot(motion.x, motion.z) < motion.length() * BreezeConfig.WIND_CHARGE_MIN_RICOCHET_RATIO) {
            return;
        }

        this.smartAnimals$bounces++;

        com.smartanimals.mechanics.Mechanics.witness(
                self,
                com.smartanimals.mechanics.Mechanic.WIND_CHARGE_RICOCHET
        );

        Vec3 reflected = new Vec3(
                axis == Direction.Axis.X ? -motion.x : motion.x,
                axis == Direction.Axis.Y ? -motion.y : motion.y,
                axis == Direction.Axis.Z ? -motion.z : motion.z
        );

        if (reflected.lengthSqr() < 1.0E-6D) {
            return;
        }

        self.setDeltaMovement(reflected);

        Vec3 outwardNormal = Vec3.atLowerCornerOf(block.getDirection().getUnitVec3i());
        Vec3 newPos = block.getLocation()
                .add(outwardNormal.scale(0.5D))
                .add(reflected.normalize().scale(0.1D));
        self.setPos(newPos);

        ci.cancel();
    }
}
