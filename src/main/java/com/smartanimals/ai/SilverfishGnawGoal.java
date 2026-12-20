package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public class SilverfishGnawGoal extends Goal {

    private static final int GNAW_INTERVAL_TICKS = 100;

    private static final int RETRY_TICKS = 20;

    private static final double MAX_GNAW_DIST = 6.0D;

    private static final double MIN_TARGET_DIST_SQR = 4.0D;

    private static final int LOS_CHECK_INTERVAL = 10;

    private final Silverfish silverfish;

    private int gnawCooldown;
    private int losCheckCooldown;
    private boolean targetHidden;

    public SilverfishGnawGoal(Silverfish silverfish) {
        this.silverfish = silverfish;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = silverfish.getTarget();
        if (target == null
                || !target.isAlive()
                || silverfish.distanceToSqr(target) <= MIN_TARGET_DIST_SQR
                || !(silverfish.level() instanceof ServerLevel serverLevel
                        && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING))) {
            return false;
        }

        if (losCheckCooldown > 0) {
            losCheckCooldown--;
        } else {
            losCheckCooldown = LOS_CHECK_INTERVAL;
            targetHidden = !silverfish.hasLineOfSight(target);
        }
        return targetHidden;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        gnawCooldown = 0;
    }

    @Override
    public void stop() {
        gnawCooldown = 0;
    }

    @Override
    public void tick() {
        if (gnawCooldown > 0) {
            gnawCooldown--;
            return;
        }
        gnawCooldown = tryGnawBlock() ? GNAW_INTERVAL_TICKS : RETRY_TICKS;
    }

    private boolean tryGnawBlock() {
        LivingEntity target = silverfish.getTarget();
        if (target == null) {
            return false;
        }

        Level level = silverfish.level();
        Vec3 eye = silverfish.getEyePosition();
        Vec3 toTarget = target.getEyePosition().subtract(eye);
        double distance = toTarget.length();
        if (distance < 0.5D) {
            return false;
        }
        Vec3 direction = toTarget.scale(1.0D / distance);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        double limit = Math.min(distance, MAX_GNAW_DIST + 1.0D);
        for (double d = 0.6D; d <= limit; d += 0.4D) {
            Vec3 point = eye.add(direction.scale(d));
            cursor.set(point.x, point.y, point.z);
            BlockState state = level.getBlockState(cursor);
            if (canGnaw(level, cursor, state)) {
                silverfish.swing(
                        InteractionHand.MAIN_HAND,
                        net.minecraft.world.item.component.SwingAnimation.DEFAULT,
                        false);
                level.destroyBlock(cursor, true, silverfish);
                level.playSound(
                        null,
                        cursor,
                        SoundEvents.SILVERFISH_HURT,
                        SoundSource.HOSTILE,
                        0.8F,
                        0.6F + silverfish.getRandom().nextFloat() * 0.4F);
                return true;
            }
        }
        return false;
    }

    private boolean canGnaw(Level level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        return state.getBlock() instanceof InfestedBlock
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.MOSSY_STONE_BRICKS)
                || state.is(Blocks.CRACKED_STONE_BRICKS)
                || state.is(Blocks.CHISELED_STONE_BRICKS)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.DEEPSLATE_BRICKS)
                || state.is(Blocks.POLISHED_DEEPSLATE);
    }
}
