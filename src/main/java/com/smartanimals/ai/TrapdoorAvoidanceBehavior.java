package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.smartanimals.mixin.PathNavigationSpeedAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

@NullMarked
public final class TrapdoorAvoidanceBehavior extends Behavior<LivingEntity> {
    private @Nullable Path lastCheckedPath;
    private @Nullable BlockPos lastCheckedTrapdoor;
    private @Nullable BlockPos lastCheckedMobPosition;
    private @Nullable BlockPos lastPathTrapdoor;
    private final BlockPos.MutableBlockPos scanPosition = new BlockPos.MutableBlockPos();
    private int lastCheckedNextNodeIndex = -1;
    private boolean lastPathCrossedTrapdoor;

    public TrapdoorAvoidanceBehavior() {
        super(Map.of(
                TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR, MemoryStatus.VALUE_PRESENT,
                TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT, MemoryStatus.REGISTERED
        ), 1);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity body) {
        if (!(body instanceof Mob mob)) {
            return false;
        }

        BlockPos rememberedTrapdoor = mob.getBrain()
                .getMemory(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR)
                .orElse(null);
        Path path = mob.getNavigation().getPath();
        if (rememberedTrapdoor == null || path == null || path.isDone()) {
            return false;
        }

        BlockPos mobPosition = mob.blockPosition();
        if (path == lastCheckedPath
                && Objects.equals(rememberedTrapdoor, lastCheckedTrapdoor)
                && Objects.equals(mobPosition, lastCheckedMobPosition)
                && path.getNextNodeIndex() == lastCheckedNextNodeIndex) {
            return lastPathCrossedTrapdoor;
        }
        lastCheckedPath = path;
        lastCheckedTrapdoor = rememberedTrapdoor;
        lastCheckedMobPosition = mobPosition;
        lastCheckedNextNodeIndex = path.getNextNodeIndex();
        lastPathCrossedTrapdoor = false;
        lastPathTrapdoor = null;

        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            BlockPos trapdoor = findOpenTrapdoorAtNode(level, mob, node);
            if (trapdoor == null) {
                continue;
            }

            lastPathTrapdoor = trapdoor;
            lastPathCrossedTrapdoor = true;
            return true;
        }
        return false;
    }

    @Override
    protected void start(ServerLevel level, LivingEntity body, long timestamp) {
        if (!(body instanceof Mob mob)) {
            return;
        }

        var navigation = mob.getNavigation();
        Path path = navigation.getPath();
        BlockPos trapdoor = lastPathTrapdoor;
        if (path == null || trapdoor == null) {
            return;
        }
        BlockPos target = path.getTarget();

        TrapdoorAwareness.RouteAttempt lastAttempt = mob.getBrain()
                .getMemory(TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT)
                .orElse(null);
        if (lastAttempt != null
                && lastAttempt.trapdoor().equals(trapdoor)
                && lastAttempt.target().equals(target)) {
            navigation.stop();
            lastCheckedPath = null;
            lastCheckedTrapdoor = null;
            lastCheckedMobPosition = null;
            lastCheckedNextNodeIndex = -1;
            lastPathTrapdoor = null;
            lastPathCrossedTrapdoor = false;
            return;
        }

        mob.getBrain().setMemory(
                TrapdoorAwareness.LAST_TRAPDOOR_ROUTE_ATTEMPT,
                new TrapdoorAwareness.RouteAttempt(trapdoor, target)
        );
        double speed = ((PathNavigationSpeedAccessor) navigation).smartAnimals$getSpeedModifier();
        navigation.stop();
        Path alternate = navigation.createPath(target, 0);
        if (alternate != null
                && alternate.canReach()
                && !crossesOpenTrapdoor(level, mob, alternate)) {
            navigation.moveTo(alternate, speed);
        }

        lastCheckedPath = navigation.getPath();
        lastCheckedTrapdoor = mob.getBrain()
                .getMemory(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR)
                .orElse(null);
        lastCheckedMobPosition = mob.blockPosition();
        lastCheckedNextNodeIndex = navigation.getPath() == null
                ? -1
                : navigation.getPath().getNextNodeIndex();
        lastPathTrapdoor = null;
        lastPathCrossedTrapdoor = false;
    }

    private boolean crossesOpenTrapdoor(ServerLevel level, Mob mob, Path path) {
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            if (findOpenTrapdoorAtNode(level, mob, node) != null) {
                return true;
            }
        }
        return false;
    }

    private @Nullable BlockPos findOpenTrapdoorAtNode(ServerLevel level, Mob mob, Node node) {
        if (isOpenTrapdoor(level, mob, node.x, node.y, node.z)) {
            return new BlockPos(node.x, node.y, node.z);
        }
        if (isOpenTrapdoor(level, mob, node.x, node.y - 1, node.z)) {
            return new BlockPos(node.x, node.y - 1, node.z);
        }
        return null;
    }

    private boolean isOpenTrapdoor(ServerLevel level, Mob mob, int x, int y, int z) {
        if (TrapdoorAwareness.isOutsideDetectionRadius(mob, x, y, z)) {
            return false;
        }
        scanPosition.set(x, y, z);
        return level.isLoaded(scanPosition)
                && TrapdoorAwareness.isOpenTrapdoor(level.getBlockState(scanPosition));
    }
}
