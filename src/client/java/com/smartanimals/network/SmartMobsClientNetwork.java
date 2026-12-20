package com.smartanimals.network;

import com.smartanimals.client.SmartAnimalsClientConfig;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public class SmartMobsClientNetwork {
   private static final AtomicReference<Consumer<SettingsData>> settingsCallback = new AtomicReference();

   private SmartMobsClientNetwork() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(SmartMobsServerNetwork.SettingsResponsePayload.TYPE, (payload, ctx) -> {
         SmartAnimalsClientConfig config = SmartAnimalsClientConfig.getInstance();
         config.applyServerSettings(payload.enabled(), payload.color(), payload.colorIndex(), payload.customColor(), payload.fontIndex(), payload.opacity(), config.getBackgroundIndex());
          Consumer<SettingsData> callback = (Consumer<SettingsData>)settingsCallback.getAndSet(null);
         if (callback != null) {
            callback.accept(new SettingsData(payload.enabled(), payload.color(), payload.colorIndex(), payload.customColor(), payload.fontIndex(), payload.opacity(), config.getBackgroundIndex()));
         }

      });
      ClientPlayConnectionEvents.JOIN.register((ClientPlayConnectionEvents.Join)(handler, sender, client) -> client.execute(() -> {
            SmartAnimalsClientConfig config = SmartAnimalsClientConfig.getInstance();
            config.reloadFromDisk();
            sendSettings(config.isMessagesEnabled(), config.getEffectiveColor(), config.getColorIndex(), config.getCustomColor(), config.getFontIndex(), config.getMessageOpacity(), config.getBackgroundIndex());
            sendVoiceSplit(config.getEscapeMobPercent());
            sendTipsEnabled(config.isTipsEnabled());
            sendModMenuFlag();
            MechanicsClient.request();
         }));
   }

   public static void sendModMenuFlag() {
      boolean present = FabricLoader.getInstance().isModLoaded("modmenu");
      if (ClientPlayNetworking.canSend(SmartMobsServerNetwork.SetModMenuPayload.TYPE)) {
         ClientPlayNetworking.send(new SmartMobsServerNetwork.SetModMenuPayload(present));
      }
   }

   public static void sendTipsEnabled(boolean enabled) {
      if (ClientPlayNetworking.canSend(SmartMobsServerNetwork.SetTipsEnabledPayload.TYPE)) {
         ClientPlayNetworking.send(new SmartMobsServerNetwork.SetTipsEnabledPayload(enabled));
      }
   }

   public static void sendVoiceSplit(int mobPercent) {
      if (ClientPlayNetworking.canSend(SmartMobsServerNetwork.SetVoiceSplitPayload.TYPE)) {
         ClientPlayNetworking.send(new SmartMobsServerNetwork.SetVoiceSplitPayload(Math.max(0, Math.min(100, mobPercent))));
      }
   }

   public static void requestSettings(Consumer<SettingsData> callback) {
      if (ClientPlayNetworking.canSend(SmartMobsServerNetwork.GetSettingsPayload.TYPE)) {
         settingsCallback.set(callback);
         ClientPlayNetworking.send(new SmartMobsServerNetwork.GetSettingsPayload());
      }
   }

   public static void sendSettings(boolean enabled, int color, int colorIndex, int customColor, int fontIndex, int opacity, int backgroundIndex) {
      if (ClientPlayNetworking.canSend(SmartMobsServerNetwork.SetSettingsPayload.TYPE)) {
         ClientPlayNetworking.send(new SmartMobsServerNetwork.SetSettingsPayload(enabled, color, colorIndex, customColor, fontIndex, opacity));
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class SettingsData {
      public final boolean enabled;
      public final int color;
      public final int colorIndex;
      public final int customColor;
      public final int fontIndex;
      public final int opacity;
      public final int backgroundIndex;

      public SettingsData(boolean enabled, int color, int colorIndex, int customColor, int fontIndex, int opacity, int backgroundIndex) {
         this.enabled = enabled;
         this.color = color;
         this.colorIndex = colorIndex;
         this.customColor = customColor;
         this.fontIndex = fontIndex;
         this.opacity = opacity;
         this.backgroundIndex = backgroundIndex;
      }
   }
}
