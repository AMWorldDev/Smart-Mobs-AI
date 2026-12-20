package com.smartanimals.network;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class PiglinFavoritesS2C {
   private PiglinFavoritesS2C() {
   }

   public static void register() {
      PayloadTypeRegistry.clientboundPlay().register(PiglinFavoritesS2C.PiglinFavoritesPayload.TYPE, PiglinFavoritesS2C.PiglinFavoritesPayload.STREAM_CODEC);
   }

   public static void send(ServerPlayer player, List<String> favorites) {
      if (player != null) {
         if (ServerPlayNetworking.canSend(player, PiglinFavoritesS2C.PiglinFavoritesPayload.TYPE)) {
            ServerPlayNetworking.send(player, new PiglinFavoritesPayload((List)(favorites == null ? List.of() : new ArrayList(favorites))));
         }
      }
   }

   public static record PiglinFavoritesPayload(List<String> favorites) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<PiglinFavoritesPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "piglin_favorites"));
      public static final StreamCodec<FriendlyByteBuf, PiglinFavoritesPayload> STREAM_CODEC = StreamCodec.ofMember(PiglinFavoritesPayload::write, PiglinFavoritesPayload::new);

      PiglinFavoritesPayload(FriendlyByteBuf buf) {
         this(readList(buf));
      }

      private static List<String> readList(FriendlyByteBuf buf) {
         int n = buf.readVarInt();
         List<String> out = new ArrayList(n);

         for(int i = 0; i < n; ++i) {
            out.add(buf.readUtf());
         }

         return out;
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeVarInt(this.favorites.size());

         for(String id : this.favorites) {
            buf.writeUtf(id == null ? "" : id);
         }

      }

      public CustomPacketPayload.Type<PiglinFavoritesPayload> type() {
         return TYPE;
      }
   }
}
