package com.smartanimals.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class GuiCacheClient {

    private GuiCacheClient() {
    }

    public static void init() {
        GuiCacheCore core = GuiCacheCore.get();

        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("smartanimals", "gui_caches"),
                new SimplePreparableReloadListener<Void>() {
                    @Override
                    protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                        return null;
                    }

                    @Override
                    protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
                        Minecraft.getInstance().execute(core::onResourceReload);
                    }
                });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {

            SmartAnimalsClientConfig.getInstance().flush();
            core.shutdown();
        });
    }
}
