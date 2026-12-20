package com.smartanimals.ai;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.entity.EndermanBucketAnimationState;
import com.smartanimals.util.GameplayTips;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageSource;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;

import java.util.EnumSet;

public class EndermanDisarmGoal extends Goal {

    private static final double ACTIVATE_DIST_SQR = 144.0;

    private static final double REACH_DIST_SQR = 36.0;

    private static final double APPROACH_GAP = 3.5;
    private static final double WATER_APPROACH_GAP = 5.5;

    private static final double GIVE_UP_DIST_SQR = 256.0;

    private static final int COOLDOWN_TICKS = 120;
    private static final int MAX_SEARCH_TICKS = 200;
    private static final int WATER_SCAN_RADIUS = 3;
    private static final int ATTACK_WINDUP_TICKS = EndermanBucketAnimationState.STEAL_LENGTH_TICKS;

    private static final double GROUND_BUCKET_DIST_SQR = 64.0;
    private static final double GROUND_BUCKET_BOX = 8.0;

    private static final int SLOT_MAINHAND = -1;
    private static final int SLOT_OFFHAND = -2;

    private final Enderman enderman;
    private final Level level;
    private final NavigationRepath<Entity> repath = new NavigationRepath<>();
    private final EntityQueryBuffer<ItemEntity> groundBucketQuery =
            new EntityQueryBuffer<>(ItemEntity.class);

    private int cooldown;
    private int searchTicks;
    private int attackTicks = -1;
    private int groundScanCooldown;
    private int waterZoneScanCooldown;
    private boolean cachedWaterZone;
    private ItemEntity cachedGroundBucket;
    private boolean succeeded;
    private ServerPlayer target;
    private final BlockPos.MutableBlockPos scanPos = new BlockPos.MutableBlockPos();

    public EndermanDisarmGoal(Enderman enderman) {
        this.enderman = enderman;
        this.level = enderman.level();
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (EndermanBucketAnimationState.phase(this.enderman) != EndermanBucketAnimationState.NONE) {
            return false;
        }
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
                && (!(this.level instanceof ServerLevel serverLevel)
                        || serverLevel.getGameRules().get(GameRules.MOB_GRIEFING))
                && targetInWaterZone(player)
                && this.enderman.distanceToSqr(player) <= ACTIVATE_DIST_SQR
                && Mechanics.enabled(Mechanic.ENDERMAN_DISARM)
                && (groundBucketNearby() || findBucketSlot(player) != Integer.MIN_VALUE);
    }

    @Override
    public boolean canContinueToUse() {
        return !this.succeeded
                && this.searchTicks < MAX_SEARCH_TICKS
                && this.target != null
                && this.enderman.getTarget() == this.target
                && this.target.isAlive()
                && targetInWaterZone(this.target)
                && this.enderman.distanceToSqr(this.target) <= GIVE_UP_DIST_SQR;
    }

    @Override
    public void start() {
        this.target = (ServerPlayer) this.enderman.getTarget();
        this.repath.reset();
        this.searchTicks = 0;
        this.attackTicks = -1;
        this.succeeded = false;
    }

    @Override
    public void stop() {
        this.target = null;
        this.enderman.getNavigation().stop();
        this.repath.reset();
        if (EndermanBucketAnimationState.phase(this.enderman) == EndermanBucketAnimationState.STEAL) {
            EndermanBucketAnimationState.stop(this.enderman);
        }
        this.cooldown = this.succeeded ? 0 : COOLDOWN_TICKS;
    }

    @Override
    public void tick() {
        this.searchTicks++;
        if (this.target == null) {
            return;
        }

        this.enderman.getLookControl().setLookAt(this.target, 30.0F, 30.0F);

        if (this.attackTicks < 0) {
            Entity objective = this.currentObjective();
            if (objective == null) {

                this.searchTicks = MAX_SEARCH_TICKS;
                return;
            }
            this.enderman.getLookControl().setLookAt(objective, 30.0F, 30.0F);
            if (this.enderman.distanceToSqr(objective) <= REACH_DIST_SQR) {
                if (!this.canCompleteSteal(objective)) {
                    this.searchTicks = MAX_SEARCH_TICKS;
                    return;
                }
                this.enderman.getNavigation().stop();
                this.repath.reset();
                this.attackTicks = ATTACK_WINDUP_TICKS;
                this.enderman.swingForAttack(InteractionHand.MAIN_HAND);
                EndermanBucketAnimationState.startSteal(this.enderman);
            } else {

                var navigation = this.enderman.getNavigation();
                if (navigation.isDone()
                        && this.repath.shouldRepath(
                                objective, this.enderman.level().getGameTime(), navigation)) {
                    Vec3 goal = objective instanceof ItemEntity item
                            ? item.position()
                            : approachPoint((ServerPlayer) objective);
                    navigation.moveTo(goal.x, goal.y, goal.z, 1.0D);
                }
            }
            return;
        }

        this.attackTicks--;
        if (this.attackTicks == 0) {
            if (this.executeSteal()) {
                EndermanBucketAnimationState.startThrow(this.enderman);
            } else {
                EndermanBucketAnimationState.stop(this.enderman);
            }
        }
    }

    private static int findBucketSlot(ServerPlayer player) {
        var inventory = player.getInventory();
        int selected = inventory.getSelectedSlot();
        if (isTakeableBucket(player.getMainHandItem())) {
            return SLOT_MAINHAND;
        }
        if (isTakeableBucket(player.getOffhandItem())) {
            return SLOT_OFFHAND;
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i != selected && isTakeableBucket(inventory.getItem(i))) {
                return i;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static ItemStack bucketAt(ServerPlayer player, int slot) {
        return switch (slot) {
            case SLOT_MAINHAND -> player.getMainHandItem();
            case SLOT_OFFHAND -> player.getOffhandItem();
            default -> player.getInventory().getItem(slot);
        };
    }

    private static void removeOneBucket(ServerPlayer player, int slot, ItemStack bucket) {
        if (bucket.getCount() > 1) {
            bucket.shrink(1);
            return;
        }

        switch (slot) {
            case SLOT_MAINHAND -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            case SLOT_OFFHAND -> player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            default -> player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
    }

    private static boolean isTakeableBucket(ItemStack stack) {
        return stack.is(Items.BUCKET) || stack.is(Items.WATER_BUCKET);
    }

    private boolean groundBucketNearby() {
        if (this.groundScanCooldown > 0) {
            this.groundScanCooldown--;
        } else {
            this.groundScanCooldown = 10;
            this.cachedGroundBucket = findGroundBucket();
        }
        ItemEntity e = this.cachedGroundBucket;
        return e != null && e.isAlive();
    }

    private ItemEntity findGroundBucket() {
        AABB box = this.enderman.getBoundingBox().inflate(GROUND_BUCKET_BOX, 3.0, GROUND_BUCKET_BOX);
        java.util.List<ItemEntity> items = this.groundBucketQuery.find(
                this.level,
                box,
                e -> e.isAlive() && isTakeableBucket(e.getItem())
        );
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ItemEntity e : items) {
            double d = this.enderman.distanceToSqr(e);
            if (d <= GROUND_BUCKET_DIST_SQR && d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    private Entity currentObjective() {
        ItemEntity ground = this.cachedGroundBucket;
        if (ground != null && !(ground.isAlive() && isTakeableBucket(ground.getItem()))) {
            this.cachedGroundBucket = null;
            ground = null;
        }
        if (ground == null && this.groundBucketNearby()) {
            ground = this.cachedGroundBucket;
        }
        if (ground != null) {
            return ground;
        }
        return this.target != null && findBucketSlot(this.target) != Integer.MIN_VALUE
                ? this.target
                : null;
    }

    private Vec3 approachPoint(ServerPlayer player) {
        Vec3 delta = this.enderman.position().subtract(player.position());
        Vec3 flat = new Vec3(delta.x, 0.0, delta.z);
        double len = flat.length();
        if (len < 1.0E-4) {
            return player.position();
        }
        flat = flat.scale(1.0 / len);
        double gap = player.isInWater() ? WATER_APPROACH_GAP : APPROACH_GAP;
        return player.position().add(flat.scale(gap));
    }

    private boolean canCompleteSteal(Entity objective) {
        if (!(this.level instanceof ServerLevel serverLevel)
                || !serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return false;
        }
        ServerPlayer player = this.target;
        if (player == null
                || !player.isAlive()
                || !targetInWaterZone(player)
                || this.enderman.distanceToSqr(player) > GIVE_UP_DIST_SQR) {
            return false;
        }
        ItemStack bucket;
        if (objective instanceof ItemEntity item) {
            bucket = item.getItem();
        } else {
            int slot = findBucketSlot(player);
            bucket = slot == Integer.MIN_VALUE ? ItemStack.EMPTY : bucketAt(player, slot);
        }
        if (bucket == null || bucket.isEmpty()) {
            return false;
        }
        return bucket.is(Items.WATER_BUCKET) || findWaterSource(player) != null;
    }

    private boolean executeSteal() {
        ServerPlayer player = this.target;
        if (player == null || !(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }

        ItemEntity ground = findGroundBucket();
        int slot = ground == null ? findBucketSlot(player) : Integer.MIN_VALUE;
        if (slot == Integer.MIN_VALUE && ground == null) {
            return false;
        }

        if (!player.isAlive()
                || !targetInWaterZone(player)
                || this.enderman.distanceToSqr(player) > GIVE_UP_DIST_SQR
                || !serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
            return false;
        }

        ItemStack bucket = ground != null ? ground.getItem() : bucketAt(player, slot);
        boolean alreadyWater = bucket.is(Items.WATER_BUCKET);
        BlockPos waterPos = null;
        if (!alreadyWater) {
            waterPos = findWaterSource(player);
            if (waterPos == null) {
                return false;
            }
        }

        if (ground != null) {
            ItemStack held = ground.getItem();
            if (held.getCount() > 1) {
                held.shrink(1);
            } else {
                ground.discard();
            }
        } else {
            removeOneBucket(player, slot, bucket);
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.broadcastChanges();

        if (waterPos != null) {
            this.level.setBlock(waterPos, Blocks.AIR.defaultBlockState(), 3);
        }
        this.enderman.spawnAtLocation(serverLevel, new ItemStack(Items.WATER_BUCKET), 0.3F);

        Mechanics.witness(this.enderman, Mechanic.ENDERMAN_DISARM);
        boolean announced = Mechanics.discover(
                player, Mechanic.ENDERMAN_DISARM, GameplayTips.mobIdOf(this.enderman), "witness");

        if (!announced || !MessageHelper.areMessagesEnabled(player)) {
            MessageHelper.sendActionBarIfEnabled(
                    player,
                    Component.translatable("message.smartmobs.enderman_stole_bucket"),
                    "minecraft:enderman",
                    MessageSource.SYSTEM
            );
        }

        this.succeeded = true;
        return true;
    }

    private boolean targetInWaterZone(ServerPlayer player) {
        if (player.isInWater()) {
            return true;
        }

        if (this.level.getFluidState(player.blockPosition()).is(FluidTags.WATER)) {
            return true;
        }
        if (this.waterZoneScanCooldown > 0) {
            this.waterZoneScanCooldown--;
        } else {
            this.waterZoneScanCooldown = 10;
            this.cachedWaterZone = findWaterSource(player) != null;
        }
        return this.cachedWaterZone;
    }

    private BlockPos findWaterSource(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -WATER_SCAN_RADIUS; dx <= WATER_SCAN_RADIUS; dx++) {
            for (int dy = -WATER_SCAN_RADIUS; dy <= WATER_SCAN_RADIUS; dy++) {
                for (int dz = -WATER_SCAN_RADIUS; dz <= WATER_SCAN_RADIUS; dz++) {
                    this.scanPos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    FluidState fluid = this.level.getFluidState(this.scanPos);
                    if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) {
                        continue;
                    }
                    double dist = this.scanPos.distSqr(center);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = this.scanPos.immutable();
                    }
                }
            }
        }
        return best;
    }
}
