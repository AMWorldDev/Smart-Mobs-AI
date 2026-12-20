package com.smartanimals.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

@Environment(EnvType.CLIENT)
public final class PiglinFavoritesClient {
   private static final List<String> FAVORITES = new CopyOnWriteArrayList();
   private static volatile long REVISION = 0L;

   private PiglinFavoritesClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(PiglinFavoritesS2C.PiglinFavoritesPayload.TYPE, (payload, ctx) -> ctx.client().execute(() -> {
            FAVORITES.clear();
            if (payload.favorites() != null) {
               FAVORITES.addAll(payload.favorites());
            }
            REVISION++;

         }));
   }

   public static long revision() {
      return REVISION;
   }

   public static void request() {
      if (ClientPlayNetworking.canSend(GetPiglinFavoritesC2S.GetPiglinFavoritesPayload.TYPE)) {
         ClientPlayNetworking.send(new GetPiglinFavoritesC2S.GetPiglinFavoritesPayload());
      }
   }

   public static void toggle(String rewardId, boolean favorite) {
      if (rewardId != null && !rewardId.isEmpty()) {
         if (ClientPlayNetworking.canSend(TogglePiglinFavoriteC2S.TogglePiglinFavoritePayload.TYPE)) {
            ClientPlayNetworking.send(new TogglePiglinFavoriteC2S.TogglePiglinFavoritePayload(rewardId, favorite));
         }
      }
   }

   public static List<String> getFavorites() {
      return Collections.unmodifiableList(new ArrayList(FAVORITES));
   }

   public static int getCount() {
      return FAVORITES.size();
   }

   public static boolean isFavorite(String rewardId) {
      return rewardId != null && FAVORITES.contains(rewardId);
   }
}
