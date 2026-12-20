package com.smartanimals.event;

import com.smartanimals.config.AxolotlBucketConfig;
import com.smartanimals.util.MessageHelper;
import com.smartanimals.util.MessageSource;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PostSpawnProcessor;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.attribute.EnvironmentAttributes;

public final class AxolotlBucketHandler {

    private AxolotlBucketHandler() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(AxolotlBucketHandler::tick);
    }

    private static void tick(MinecraftServer server) {
        long gameTime = server.overworld().getGameTime();
        if (gameTime % AxolotlBucketConfig.TICK_CHECK_INTERVAL != 0L) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tryEscape(player);
        }
    }

    private static void tryEscape(ServerPlayer player) {
        if (player.isSpectator()) {
            return;
        }

        ServerLevel level = player.level();

        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);

        InteractionHand hand = null;
        ItemStack bucket = null;
        if (containsAxolotl(main)) {
            hand = InteractionHand.MAIN_HAND;
            bucket = main;
        } else if (containsAxolotl(off)) {
            hand = InteractionHand.OFF_HAND;
            bucket = off;
        }

        if (bucket == null) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.AXOLOTL_BUCKET)) {
            return;
        }

        BlockPos target = pickPourSpot(level, player.blockPosition());
        if (target == null) {

            return;
        }

        if (isTooHot(level, target)) {
            return;
        }

        com.smartanimals.util.GameplayTips.fire(
                player, "tip.smartmobs.axolotl_bucket", "minecraft:axolotl");

        if (level.getRandom().nextFloat() >= AxolotlBucketConfig.ESCAPE_CHANCE) {
            return;
        }

        if (level.getBlockState(target).isAir()) {
            level.setBlock(target, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        }

        Axolotl escaped = spawnFromBucket(level, bucket, target);
        if (escaped == null) {
            return;
        }

        player.setItemInHand(hand, new ItemStack(Items.BUCKET));

        level.playSound(
                null,
                target,
                SoundEvents.BUCKET_EMPTY,
                SoundSource.NEUTRAL,
                1.0F,
                1.0F
        );

        MessageHelper.sendActionBarIfEnabled(
                player,
                Component.translatable("message.smartmobs.axolotl_escaped"),
                "minecraft:axolotl",
                MessageSource.SYSTEM
        );
    }

    private static boolean containsAxolotl(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.AXOLOTL_BUCKET;
    }

    private static BlockPos pickPourSpot(ServerLevel level, BlockPos feet) {
        if (canPourAt(level, feet)) {
            return feet;
        }

        BlockPos below = feet.below();
        if (canPourAt(level, below)) {
            return below;
        }

        return null;
    }

    private static boolean canPourAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || level.getFluidState(pos).isSourceOfType(Fluids.WATER);
    }

    private static boolean isTooHot(ServerLevel level, BlockPos pos) {
        if (Boolean.TRUE.equals(
                level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos))) {
            return true;
        }

        if (level.getBiome(pos).value().getBaseTemperature()
                >= AxolotlBucketConfig.HOT_BIOME_TEMPERATURE) {
            return true;
        }

        return hasNearbyLava(level, pos);
    }

    private static boolean hasNearbyLava(ServerLevel level, BlockPos pos) {
        int radius = AxolotlBucketConfig.LAVA_SCAN_RADIUS;

        for (BlockPos probe : BlockPos.betweenClosed(
                pos.offset(-radius, -1, -radius), pos.offset(radius, radius, radius))) {
            if (level.getFluidState(probe).is(FluidTags.LAVA)) {
                return true;
            }
        }

        return false;
    }

    private static Axolotl spawnFromBucket(ServerLevel level, ItemStack bucket, BlockPos pos) {
        PostSpawnProcessor<Axolotl> processor =
                EntityType.createDefaultStackConfig(level, bucket, null);

        Axolotl axolotl = EntityTypes.AXOLOTL.create(
                level,
                processor,
                pos,
                EntitySpawnReason.BUCKET,
                true,
                false
        );

        if (axolotl == null) {
            return null;
        }

        CustomData data = bucket.getOrDefault(
                DataComponents.BUCKET_ENTITY_DATA,
                CustomData.EMPTY
        );
        axolotl.loadFromBucketTag(data.copyTag());
        axolotl.setFromBucket(true);

        axolotl.setPos(
                pos.getX() + 0.5D,
                pos.getY() + 0.0D,
                pos.getZ() + 0.5D
        );

        level.addFreshEntity(axolotl);
        axolotl.playAmbientSound();

        return axolotl;
    }
}
