package com.smartanimals.mixin;

import com.smartanimals.config.SnowDriftConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
public class SnowballDriftMixin {

    @Inject(
            method = "onHit",
            at = @At("TAIL")
    )
    private void smartAnimals$leaveDrift(HitResult hit, CallbackInfo ci) {
        if (!((Object) this instanceof Snowball self)) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.SNOW_DRIFT)) {
            return;
        }

        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getDirection() != Direction.UP) {
            return;
        }

        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }

        BlockPos driftPos = blockHit.getBlockPos().above();
        BlockState surface = level.getBlockState(driftPos);

        boolean alreadyDrift = surface.is(Blocks.SNOW);
        if (!surface.isAir() && !alreadyDrift) {
            return;
        }

        if (!level.getBiome(driftPos).value().shouldSnow(level, driftPos)) {
            return;
        }

        int layers = alreadyDrift ? surface.getValue(SnowLayerBlock.LAYERS) : 0;
        int cap = Math.min(
                Math.max(SnowDriftConfig.SNOWBALL_DRIFT_MAX_LAYERS, 1),
                SnowLayerBlock.MAX_HEIGHT
        );
        if (layers >= cap) {

            return;
        }

        if (level.getRandom().nextFloat() >= smartAnimals$chance(level, driftPos)) {
            return;
        }

        layers++;

        level.setBlock(
                driftPos,
                Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers),
                Block.UPDATE_ALL
        );

        level.sendParticles(
                ParticleTypes.SNOWFLAKE,
                driftPos.getX() + 0.5D,
                driftPos.getY() + layers / 8.0D + 0.05D,
                driftPos.getZ() + 0.5D,
                8,
                0.35D,
                0.08D,
                0.35D,
                0.0D
        );

        if (self.getOwner() instanceof net.minecraft.server.level.ServerPlayer thrower) {
            com.smartanimals.mechanics.Mechanics.discover(
                    thrower, com.smartanimals.mechanics.Mechanic.SNOW_DRIFT);
        }
    }

    private static float smartAnimals$chance(ServerLevel level, BlockPos pos) {
        if (!level.isRainingAt(pos)) {
            return SnowDriftConfig.SNOWBALL_DRIFT_CHANCE;
        }
        if (level.isThundering()) {
            return SnowDriftConfig.SNOWBALL_DRIFT_CHANCE_STORM;
        }
        return SnowDriftConfig.SNOWBALL_DRIFT_CHANCE_SNOWING;
    }
}
