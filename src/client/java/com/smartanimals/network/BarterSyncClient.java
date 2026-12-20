package com.smartanimals.network;

import com.smartanimals.ai.BarterDataSnapshot;
import com.smartanimals.client.gui.BarterClientSession;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

@Environment(EnvType.CLIENT)
public final class BarterSyncClient {
   private BarterSyncClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(BarterSyncS2C.BarterSyncPayload.TYPE, (payload, ctx) -> {
         BarterDataSnapshot snapshot = payload.snapshot();
         ctx.client().execute(() -> BarterClientSession.get().apply(snapshot));
      });
   }
}
