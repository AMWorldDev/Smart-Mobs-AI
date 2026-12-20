package com.smartanimals.network;

import com.smartanimals.event.SmartMobsJoinHandler;
import com.smartanimals.util.ClientModFlags;
import com.smartanimals.util.EscapeMessageSettings;
import com.smartanimals.util.SmartMobsMessages;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class SmartMobsServerNetwork {
   private SmartMobsServerNetwork() {
   }

   public static void register() {
      PayloadTypeRegistry.serverboundPlay().register(SmartMobsServerNetwork.GetSettingsPayload.TYPE, SmartMobsServerNetwork.GetSettingsPayload.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(SmartMobsServerNetwork.SetSettingsPayload.TYPE, SmartMobsServerNetwork.SetSettingsPayload.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(SmartMobsServerNetwork.SetVoiceSplitPayload.TYPE, SmartMobsServerNetwork.SetVoiceSplitPayload.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(SmartMobsServerNetwork.SetTipsEnabledPayload.TYPE, SmartMobsServerNetwork.SetTipsEnabledPayload.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(SmartMobsServerNetwork.SetModMenuPayload.TYPE, SmartMobsServerNetwork.SetModMenuPayload.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SmartMobsServerNetwork.SettingsResponsePayload.TYPE, SmartMobsServerNetwork.SettingsResponsePayload.STREAM_CODEC);
      ServerPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.GetSettingsPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> sendSettingsResponse(ctx.player())));
      ServerPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.SetSettingsPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            SmartMobsMessages.setSettings(ctx.player(), payload.enabled(), payload.color(), payload.colorIndex(), payload.customColor(), payload.fontIndex(), payload.opacity());
            sendSettingsResponse(ctx.player());
         }));
      ServerPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.SetVoiceSplitPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> EscapeMessageSettings.setMobPercent(ctx.player(), payload.mobPercent())));
      ServerPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.SetTipsEnabledPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> SmartMobsMessages.setTipsEnabled(ctx.player(), payload.enabled())));
      ServerPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.SetModMenuPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            ClientModFlags.setHasModMenu(ctx.player().getUUID(), payload.present());
            SmartMobsJoinHandler.maybeSendWelcome(ctx.player());
         }));
      GetPiglinFavoritesC2S.register();
      PiglinFavoritesS2C.register();
      TogglePiglinFavoriteC2S.register();
      GetPiglinDiscoveredC2S.register();
      PiglinDiscoveredS2C.register();
      GetMechanicsC2S.register();
      SetMechanicC2S.register();
      SetGoldPickupC2S.register();
      SetDifficultyC2S.register();
      MechanicsStateS2C.register();
   }

   public static void sendSettingsResponse(ServerPlayer player) {
      if (ServerPlayNetworking.canSend(player, SmartMobsServerNetwork.SettingsResponsePayload.TYPE)) {
         ServerPlayNetworking.send(player, new SettingsResponsePayload(SmartMobsMessages.isEnabled(player), SmartMobsMessages.getMessageColor(player), SmartMobsMessages.getColorIndex(player), SmartMobsMessages.getCustomColor(player), SmartMobsMessages.getFontIndex(player), SmartMobsMessages.getOpacity(player)));
      }
   }

   public static record GetSettingsPayload() implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<GetSettingsPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "get_settings"));
      public static final StreamCodec<FriendlyByteBuf, GetSettingsPayload> STREAM_CODEC = StreamCodec.unit(new GetSettingsPayload());

      public CustomPacketPayload.Type<GetSettingsPayload> type() {
         return TYPE;
      }
   }

   public static record SetSettingsPayload(boolean enabled, int color, int colorIndex, int customColor, int fontIndex, int opacity) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SetSettingsPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "set_settings"));
      public static final StreamCodec<FriendlyByteBuf, SetSettingsPayload> STREAM_CODEC = StreamCodec.ofMember(SetSettingsPayload::write, SetSettingsPayload::new);

      SetSettingsPayload(FriendlyByteBuf buf) {
         this(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeBoolean(this.enabled);
         buf.writeInt(this.color);
         buf.writeInt(this.colorIndex);
         buf.writeInt(this.customColor);
         buf.writeInt(this.fontIndex);
         buf.writeInt(this.opacity);
      }

      public CustomPacketPayload.Type<SetSettingsPayload> type() {
         return TYPE;
      }
   }

   public static record SetVoiceSplitPayload(int mobPercent) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SetVoiceSplitPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "set_voice_split"));
      public static final StreamCodec<FriendlyByteBuf, SetVoiceSplitPayload> STREAM_CODEC = StreamCodec.ofMember(SetVoiceSplitPayload::write, SetVoiceSplitPayload::new);

      SetVoiceSplitPayload(FriendlyByteBuf buf) {
         this(buf.readVarInt());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeVarInt(this.mobPercent);
      }

      public CustomPacketPayload.Type<SetVoiceSplitPayload> type() {
         return TYPE;
      }
   }

   public static record SetTipsEnabledPayload(boolean enabled) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SetTipsEnabledPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "set_tips_enabled"));
      public static final StreamCodec<FriendlyByteBuf, SetTipsEnabledPayload> STREAM_CODEC = StreamCodec.ofMember(SetTipsEnabledPayload::write, SetTipsEnabledPayload::new);

      SetTipsEnabledPayload(FriendlyByteBuf buf) {
         this(buf.readBoolean());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeBoolean(this.enabled);
      }

      public CustomPacketPayload.Type<SetTipsEnabledPayload> type() {
         return TYPE;
      }
   }

   public static record SetModMenuPayload(boolean present) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SetModMenuPayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "has_mod_menu"));
      public static final StreamCodec<FriendlyByteBuf, SetModMenuPayload> STREAM_CODEC = StreamCodec.ofMember(SetModMenuPayload::write, SetModMenuPayload::new);

      SetModMenuPayload(FriendlyByteBuf buf) {
         this(buf.readBoolean());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeBoolean(this.present);
      }

      public CustomPacketPayload.Type<SetModMenuPayload> type() {
         return TYPE;
      }
   }

   public static record SettingsResponsePayload(boolean enabled, int color, int colorIndex, int customColor, int fontIndex, int opacity) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SettingsResponsePayload> TYPE = new CustomPacketPayload.Type(Identifier.tryBuild("smartanimals", "settings_response"));
      public static final StreamCodec<FriendlyByteBuf, SettingsResponsePayload> STREAM_CODEC = StreamCodec.ofMember(SettingsResponsePayload::write, SettingsResponsePayload::new);

      SettingsResponsePayload(FriendlyByteBuf buf) {
         this(buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
      }

      private void write(FriendlyByteBuf buf) {
         buf.writeBoolean(this.enabled);
         buf.writeInt(this.color);
         buf.writeInt(this.colorIndex);
         buf.writeInt(this.customColor);
         buf.writeInt(this.fontIndex);
         buf.writeInt(this.opacity);
      }

      public CustomPacketPayload.Type<SettingsResponsePayload> type() {
         return TYPE;
      }
   }
}
