package com.smartanimals.network;

import com.smartanimals.ai.PiglinTradeData;
import java.util.ArrayList;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class TogglePiglinFavoriteC2S {
   private TogglePiglinFavoriteC2S() {
   }

   public static void register() {
      PayloadTypeRegistry.serverboundPlay().register(TogglePiglinFavoriteC2S.TogglePiglinFavoritePayload.TYPE, TogglePiglinFavoriteC2S.TogglePiglinFavoritePayload.STREAM_CODEC);
      ServerPlayNetworking.registerGlobalReceiver(TogglePiglinFavoriteC2S.TogglePiglinFavoritePayload.TYPE, (payload, ctx) -> {
         ServerPlayer player = ctx.player();
         if (player != null && player.level() != null) {
            if (player.level() instanceof ServerLevel) {
               ServerLevel level = player.level();
               String rid = payload.rewardId();
               if (rid != null && !rid.isEmpty()) {
                  PiglinTradeData.get(level).setFavorite(player.getUUID(), rid, payload.favorite());
                  PiglinFavoritesS2C.send(player, new ArrayList(PiglinTradeData.get(level).getFavorites(player.getUUID())));
               }
            }
         }
      });
   }

   public static record TogglePiglinFavoritePayload(String rewardId, boolean favorite) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<TogglePiglinFavoritePayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "toggle_piglin_favorite"));
      public static final StreamCodec<FriendlyByteBuf, TogglePiglinFavoritePayload> STREAM_CODEC = StreamCodec.ofMember(TogglePiglinFavoritePayload::write, TogglePiglinFavoritePayload::new);

      TogglePiglinFavoritePayload(FriendlyByteBuf buf) {
         this(buf.readUtf(), buf.readBoolean());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeUtf(this.rewardId == null ? "" : this.rewardId);
         buf.writeBoolean(this.favorite);
      }

      public CustomPacketPayload.Type<TogglePiglinFavoritePayload> type() {
         return TYPE;
      }
   }
}
