package com.smartanimals.ai;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.WeakHashMap;

public final class DogCarpetSearchCache {

    private static final Map<ServerLevel, Long> REVISIONS = new WeakHashMap<>();
    private DogCarpetSearchCache() {
    }

    public static void register() {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, newlyLoaded) -> invalidateIfTracked(level));
        ServerChunkEvents.CHUNK_GENERATE.register((level, chunk) -> invalidateIfTracked(level));
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> invalidateIfTracked(level));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> REVISIONS.clear());
    }

    static long revision(ServerLevel level) {
        return REVISIONS.getOrDefault(level, 0L);
    }

    static void trackNegativeSearch(ServerLevel level) {
        REVISIONS.putIfAbsent(level, 0L);
    }

    static boolean negativeMemoMatches(
            boolean cachedNoCarpet,
            long cachedOrigin,
            long cachedRevision,
            long origin,
            long revision
    ) {
        return cachedNoCarpet
                && cachedOrigin == origin
                && cachedRevision == revision;
    }

    static boolean carpetMembershipChanged(boolean oldCarpet, boolean newCarpet) {
        return oldCarpet != newCarpet;
    }

    static boolean isSearchCarpet(BlockState state) {
        return CarpetBlocks.SEARCH_CARPETS.contains(state.getBlock());
    }

    public static void onBlockStateChanged(
            ServerLevel level,
            BlockState oldState,
            BlockState newState
    ) {
        if (!REVISIONS.containsKey(level) || oldState == null) {
            return;
        }
        boolean oldCarpet = isSearchCarpet(oldState);
        boolean newCarpet = isSearchCarpet(newState);
        if (carpetMembershipChanged(oldCarpet, newCarpet)) {
            invalidateIfTracked(level);
        }
    }

    private static void invalidateIfTracked(ServerLevel level) {
        Long revision = REVISIONS.get(level);
        if (revision != null) {
            REVISIONS.put(level, revision + 1L);
        }
    }

    private static final class CarpetBlocks {
        private static final Set<Block> SEARCH_CARPETS = Collections.newSetFromMap(
                new IdentityHashMap<>());

        static {
            Collections.addAll(SEARCH_CARPETS,
                    Blocks.CARPET.white(), Blocks.CARPET.orange(), Blocks.CARPET.magenta(),
                    Blocks.CARPET.lightBlue(), Blocks.CARPET.yellow(), Blocks.CARPET.lime(),
                    Blocks.CARPET.pink(), Blocks.CARPET.gray(), Blocks.CARPET.lightGray(),
                    Blocks.CARPET.cyan(), Blocks.CARPET.purple(), Blocks.CARPET.blue(),
                    Blocks.CARPET.brown(), Blocks.CARPET.green(), Blocks.CARPET.red(),
                    Blocks.CARPET.black());
        }
    }
}
