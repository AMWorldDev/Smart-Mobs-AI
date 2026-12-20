package com.smartanimals.network;

import com.smartanimals.ai.PiglinTradeData;
import java.util.ArrayList;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class GetPiglinFavoritesC2S {
   private GetPiglinFavoritesC2S() {
   }

   public static void register() {
      PayloadTypeRegistry.serverboundPlay().register(GetPiglinFavoritesC2S.GetPiglinFavoritesPayload.TYPE, GetPiglinFavoritesC2S.GetPiglinFavoritesPayload.STREAM_CODEC);
      ServerPlayNetworking.registerGlobalReceiver(GetPiglinFavoritesC2S.GetPiglinFavoritesPayload.TYPE, (payload, ctx) -> {
         ServerPlayer player = ctx.player();
         if (player != null && player.level() != null) {
            if (player.level() instanceof ServerLevel) {
               ServerLevel level = player.level();
               Set<String> favs = PiglinTradeData.get(level).getFavorites(player.getUUID());
               PiglinFavoritesS2C.send(player, new ArrayList(favs));
            }
         }
      });
   }

   public static record GetPiglinFavoritesPayload() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<GetPiglinFavoritesPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "get_piglin_favorites"));
      public static final StreamCodec<FriendlyByteBuf, GetPiglinFavoritesPayload> STREAM_CODEC = StreamCodec.unit(new GetPiglinFavoritesPayload());

      public GetPiglinFavoritesPayload(FriendlyByteBuf buf) {
         this();
      }

      public GetPiglinFavoritesPayload() {
      }

      public CustomPacketPayload.Type<GetPiglinFavoritesPayload> type() {
         return TYPE;
      }
   }
}
