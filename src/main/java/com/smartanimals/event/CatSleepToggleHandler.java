package com.smartanimals.event;

import com.smartanimals.ai.CatManualSleep;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.feline.Cat;

public class CatSleepToggleHandler {

    private CatSleepToggleHandler() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!(entity instanceof Cat cat)) {
                return InteractionResult.PASS;
            }
            if (!cat.isTame() || !cat.isOwnedBy(player)) {
                return InteractionResult.PASS;
            }

            if (!player.isShiftKeyDown()) {
                if (world instanceof net.minecraft.server.level.ServerLevel
                        && CatManualSleep.isRequested(cat)) {
                    CatManualSleep.clear(cat);
                    com.smartanimals.network.CatSleepSyncS2C.sendToTracking(cat, false, true);
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }

            if (world instanceof net.minecraft.server.level.ServerLevel) {
                boolean nowSleeping = CatManualSleep.toggle(cat);

                com.smartanimals.network.CatSleepSyncS2C.sendToTracking(cat, nowSleeping, true);
            }

            return InteractionResult.SUCCESS;
        });
    }
}
