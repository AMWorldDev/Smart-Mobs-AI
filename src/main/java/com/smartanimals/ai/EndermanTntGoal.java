package com.smartanimals.ai;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.util.GameplayTips;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageSource;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class EndermanTntGoal extends Goal {

    private static final double ENGAGE_DIST_SQR = 196.0;

    private static final double PICKUP_DIST_SQR = 49.0;

    private static final double THROW_DIST_SQR = 100.0;

    private static final double GIVE_UP_DIST_SQR = 324.0;

    private static final int COOLDOWN_TICKS = 220;
    private static final int CARRY_TICKS = 18;
    private static final int MAX_SEARCH_TICKS = 160;
    private static final int FUSE_TICKS = 70;
    private static final double THROW_SPEED = 1.15;

    private final Enderman enderman;
    private final net.minecraft.world.level.Level level;
    private final EntityQueryBuffer<ItemEntity> tntQuery =
            new EntityQueryBuffer<>(ItemEntity.class);

    private int cooldown;
    private int searchTicks;
    private int repathCooldown;
    private int carryTicks = -1;
    private int tntScanCooldown;
    private ItemEntity cachedTnt;
    private boolean succeeded;
    private ServerPlayer target;
    private ItemEntity tnt;

    public EndermanTntGoal(Enderman enderman) {
        this.enderman = enderman;
        this.level = enderman.level();
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        if (this.enderman.isPassenger()) {
            return false;
        }
        LivingEntity current = this.enderman.getTarget();
        return current instanceof ServerPlayer player
                && player.isAlive()
                && !player.isSpectator()
                && this.enderman.distanceToSqr(player) <= ENGAGE_DIST_SQR
                && Mechanics.enabled(Mechanic.ENDERMAN_TNT)
                && tntNearby() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.succeeded
                && this.searchTicks < MAX_SEARCH_TICKS
                && this.target != null
                && this.enderman.getTarget() == this.target
                && this.target.isAlive()
                && this.enderman.distanceToSqr(this.target) <= GIVE_UP_DIST_SQR;
    }

    @Override
    public void start() {
        this.target = (ServerPlayer) this.enderman.getTarget();
        this.tnt = findTnt();
        this.searchTicks = 0;
        this.repathCooldown = 0;
        this.carryTicks = -1;
        this.succeeded = false;
        if (this.tnt != null && this.tnt.isAlive()) {
            this.enderman.getNavigation().moveTo(
                    this.tnt.getX(), this.tnt.getY(), this.tnt.getZ(), 1.0);
            this.repathCooldown = 10;
        }
    }

    @Override
    public void stop() {
        this.target = null;
        this.tnt = null;
        this.cooldown = this.succeeded ? COOLDOWN_TICKS / 2 : COOLDOWN_TICKS;
    }

    @Override
    public void tick() {
        this.searchTicks++;
        if (this.repathCooldown > 0) {
            this.repathCooldown--;
        }
        if (this.target == null) {
            return;
        }

        this.enderman.getLookControl().setLookAt(this.target, 30.0F, 30.0F);

        if (this.carryTicks < 0) {

            var navigation = this.enderman.getNavigation();
            if (this.tnt != null && this.tnt.isAlive()
                    && this.repathCooldown == 0
                    && navigation.isDone()) {
                navigation.moveTo(this.tnt.getX(), this.tnt.getY(), this.tnt.getZ(), 1.0);
                this.repathCooldown = 10;
            }
            if (this.tnt == null || !this.tnt.isAlive()
                    || this.enderman.distanceToSqr(this.tnt) > PICKUP_DIST_SQR * 2.0) {
                return;
            }
            if (this.enderman.distanceToSqr(this.tnt) <= 4.0) {
                takeTnt();
            }
            return;
        }

        this.carryTicks--;
        if (this.carryTicks % 6 == 0) {
            this.enderman.swingForAttack(InteractionHand.MAIN_HAND);
        }
        if (this.carryTicks <= 0) {
            throwCharge();
        }
    }

    private void takeTnt() {
        if (this.tnt == null || !this.tnt.isAlive()) {
            this.carryTicks = -1;
            return;
        }
        ItemStack stack = this.tnt.getItem();
        if (stack.getCount() > 1) {
            stack.shrink(1);
        } else {
            this.tnt.discard();
        }
        this.carryTicks = CARRY_TICKS;
        this.enderman.swingForAttack(InteractionHand.MAIN_HAND);
    }

    private void throwCharge() {
        ServerPlayer player = this.target;
        if (player == null || !(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!player.isAlive() || this.enderman.distanceToSqr(player) > THROW_DIST_SQR * 4.0) {
            return;
        }

        Vec3 from = this.enderman.getEyePosition().add(0.0, -0.15, 0.0);
        Vec3 to = player.getEyePosition();
        Vec3 flat = new Vec3(to.x - from.x, 0.0, to.z - from.z);
        double dist = flat.length();
        Vec3 dir = dist > 0.001
                ? flat.normalize().scale(THROW_SPEED)
                : new Vec3(0.0, 0.0, THROW_SPEED);

        dir = dir.add(0.0, Math.min(0.55, 1.6 / Math.max(2.0, dist)), 0.0);

        PrimedTnt charge = new PrimedTnt(serverLevel, from.x, from.y, from.z, this.enderman);
        charge.setFuse(FUSE_TICKS);
        charge.setDeltaMovement(dir);
        serverLevel.addFreshEntity(charge);

        Mechanics.witness(this.enderman, Mechanic.ENDERMAN_TNT);
        boolean announced = Mechanics.discover(
                player, Mechanic.ENDERMAN_TNT, GameplayTips.mobIdOf(this.enderman), "witness");
        if (!announced || !MessageHelper.areMessagesEnabled(player)) {
            MessageHelper.sendActionBarIfEnabled(
                    player,
                    Component.translatable("message.smartmobs.enderman_threw_tnt"),
                    "minecraft:enderman",
                    MessageSource.SYSTEM
            );
        }

        this.succeeded = true;
    }

    private ItemEntity tntNearby() {
        if (this.tntScanCooldown > 0) {
            this.tntScanCooldown--;
        } else {
            this.tntScanCooldown = 10;
            this.cachedTnt = findTnt();
        }
        ItemEntity e = this.cachedTnt;
        return e != null && e.isAlive() ? e : null;
    }

    private ItemEntity findTnt() {
        AABB box = this.enderman.getBoundingBox().inflate(7.0, 4.0, 7.0);
        List<ItemEntity> items = this.tntQuery.find(
                this.level,
                box,
                e -> e.isAlive() && e.getItem().is(Items.TNT)
        );
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ItemEntity e : items) {
            double d = this.enderman.distanceToSqr(e);
            if (d <= PICKUP_DIST_SQR && d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }
}
