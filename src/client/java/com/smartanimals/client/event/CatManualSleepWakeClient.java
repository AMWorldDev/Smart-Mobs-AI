package com.smartanimals.client.event;

import com.smartanimals.network.CatSleepClient;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.feline.Cat;

public final class CatManualSleepWakeClient {

    private CatManualSleepWakeClient() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!(entity instanceof Cat cat)
                    || player.isShiftKeyDown()
                    || !cat.isTame()
                    || !cat.isOwnedBy(player)
                    || !CatSleepClient.isManualSleep(cat.getId())) {
                return InteractionResult.PASS;
            }

            return InteractionResult.SUCCESS;
        });
    }
}
