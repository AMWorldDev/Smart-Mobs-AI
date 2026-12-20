package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Set;

@NullMarked
public final class OpenTrapdoorSensor extends Sensor<LivingEntity> {
    private static final double ACTIVATE_PLAYER_DISTANCE = 32.0D;
    private static final double DEACTIVATE_PLAYER_DISTANCE = 40.0D;
    private static final long NEGATIVE_SCAN_TTL_TICKS = 20L;

    private final BlockPos.MutableBlockPos scanPosition = new BlockPos.MutableBlockPos();
    private BlockPos cachedTrapdoor;
    private long negativeScanOrigin = Long.MIN_VALUE;
    private long negativeScanUntil;
    private boolean active;

    public OpenTrapdoorSensor() {
        super(20);
    }

    @Override
    protected void doTick(ServerLevel level, LivingEntity body) {
        double playerDistance = active ? DEACTIVATE_PLAYER_DISTANCE : ACTIVATE_PLAYER_DISTANCE;
        Player nearestPlayer = level.getNearestPlayer(body, playerDistance);
        boolean hasCombatTarget = body instanceof Mob mob
                && mob.getTarget() != null
                && mob.getTarget().isAlive();
        if (nearestPlayer == null && !hasCombatTarget) {
            active = false;
            clearMemories(body.getBrain());
            return;
        }

        active = true;
        updateNearbyTrapdoor(level, body);
    }

    private void updateNearbyTrapdoor(ServerLevel level, LivingEntity body) {
        BlockPos origin = body.blockPosition();

        if (cachedTrapdoor != null && isCachedTrapdoorValid(level, origin)) {
            rememberTrapdoor(body.getBrain(), cachedTrapdoor);
            return;
        }
        long now = level.getGameTime();
        long originKey = origin.asLong();
        if (cachedTrapdoor == null
                && negativeScanOrigin == originKey
                && now < negativeScanUntil) {
            clearMemories(body.getBrain());
            return;
        }

        int foundX = 0;
        int foundY = 0;
        int foundZ = 0;
        boolean found = false;

        for (long offset : TrapdoorScanOffsets.VALUES) {
            int dx = TrapdoorScanOffsets.x(offset);
            int dy = TrapdoorScanOffsets.y(offset);
            int dz = TrapdoorScanOffsets.z(offset);
            scanPosition.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
            if (level.isLoaded(scanPosition)
                    && TrapdoorAwareness.isOpenTrapdoor(level.getBlockState(scanPosition))) {
                foundX = scanPosition.getX();
                foundY = scanPosition.getY();
                foundZ = scanPosition.getZ();
                found = true;
                break;
            }
        }

        Brain<?> brain = body.getBrain();
        if (!found) {
            cachedTrapdoor = null;
            negativeScanOrigin = originKey;
            negativeScanUntil = now + NEGATIVE_SCAN_TTL_TICKS;
            clearMemories(brain);
            return;
        }

        cachedTrapdoor = new BlockPos(foundX, foundY, foundZ);
        negativeScanUntil = 0L;
        rememberTrapdoor(brain, cachedTrapdoor);
    }

    private boolean isCachedTrapdoorValid(ServerLevel level, BlockPos origin) {
        int dx = origin.getX() - cachedTrapdoor.getX();
        int dy = origin.getY() - cachedTrapdoor.getY();
        int dz = origin.getZ() - cachedTrapdoor.getZ();
        if (dx * dx + dy * dy + dz * dz
                > TrapdoorAwareness.DETECTION_RADIUS * TrapdoorAwareness.DETECTION_RADIUS) {
            return false;
        }
        if (!level.isLoaded(cachedTrapdoor)) {
            return false;
        }
        return TrapdoorAwareness.isOpenTrapdoor(level.getBlockState(cachedTrapdoor));
    }

    private static void rememberTrapdoor(Brain<?> brain, BlockPos trapdoor) {
        if (!brain.isMemoryValue(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR, trapdoor)) {
            if (brain.hasMemoryValue(TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT)) {
                brain.eraseMemory(TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT);
            }
            brain.setMemory(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR, trapdoor);
        }
    }

    private static void clearMemories(Brain<?> brain) {
        if (brain.hasMemoryValue(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR)) {
            brain.eraseMemory(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR);
        }
        if (brain.hasMemoryValue(TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT)) {
            brain.eraseMemory(TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT);
        }
    }

    @Override
    public Set<MemoryModuleType<?>> requires() {
        return Set.of(
                TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR,
                TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT
        );
    }
}
