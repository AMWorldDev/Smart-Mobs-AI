package com.smartanimals.event;

import com.smartanimals.util.CowMilkData;
import com.smartanimals.util.MessageHelper;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public class CowMilkHandler {

    private static final long ALARM_COOLDOWN = 40L;

    private static long lastAlarmTime = -100L;

    public static void register() {

        UseEntityCallback.EVENT.register(
                (player, world, hand, entity, hitResult) -> {

                    if (world.isClientSide()) {
                        return InteractionResult.PASS;
                    }

                    if (!(entity instanceof Cow cow)) {
                        return InteractionResult.PASS;
                    }

                    if (!(world instanceof ServerLevel serverLevel)) {
                        return InteractionResult.PASS;
                    }

                    var held = hand == InteractionHand.MAIN_HAND
                            ? player.getMainHandItem()
                            : player.getOffhandItem();

                    if (held.getItem() != Items.BUCKET) {
                        return InteractionResult.PASS;
                    }

                    if (!com.smartanimals.mechanics.Mechanics.enabled(
                            com.smartanimals.mechanics.Mechanic.COW_MILK_LIMIT)) {
                        return InteractionResult.PASS;
                    }

                    CowMilkData data =
                            CowMilkData.get(serverLevel);

                    if (data.isEmptied(
                            cow.getUUID(),
                            CowMilkData.gameTime(serverLevel)
                    )) {

                        com.smartanimals.mechanics.Mechanics.witness(
                                cow,
                                com.smartanimals.mechanics.Mechanic.COW_MILK_LIMIT
                        );

                        alarm(
                                player,
                                cow,
                                serverLevel
                        );

                        return InteractionResult.FAIL;
                    }

                    return InteractionResult.PASS;
                }
        );
    }

    private static void alarm(
            Player player,
            Cow cow,
            ServerLevel level) {

        long currentTime =
                level.getGameTime();

        if (currentTime - lastAlarmTime
                < ALARM_COOLDOWN) {

            return;
        }

        lastAlarmTime = currentTime;

        cow.playSound(
                SoundEvents.COW_MILK,
                1.0F,
                1.0F
        );

        MessageHelper.sendActionBarIfEnabled(
                player,
                Component.translatable(
                        "message.smartmobs.cow_empty"
                ),
                net.minecraft.world.entity.EntityType.getKey(cow.getType()).toString(),
                com.smartanimals.util.MessageSource.SYSTEM
        );
    }

    private CowMilkHandler() {
    }
}

