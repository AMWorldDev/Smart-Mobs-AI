package com.smartanimals.ai;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.smartanimals.mixin.BrainActivityRequirementsAccessor;
import com.smartanimals.mixin.BrainSensorAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class TrapdoorAwareness {
    public static final String INITIALIZED_TAG = "SmartAnimalsTrapdoorAwarenessInitialized";
    public static final String AWARE_TAG = "SmartAnimalsTrapdoorAwareness";
    public static final String ROLL_VERSION_TAG = "SmartAnimalsTrapdoorAwarenessRollVersion";
    public static final int ROLL_VERSION = 1;
    public static final int DETECTION_RADIUS = 10;

    private static boolean registered;

    public static final MemoryModuleType<BlockPos> NEARBY_OPEN_TRAPDOOR =
            Registry.register(
                    BuiltInRegistries.MEMORY_MODULE_TYPE,
                    id("nearby_open_trapdoor"),
                    new MemoryModuleType<>(Optional.empty())
            );
    public static final MemoryModuleType<RouteAttempt> LAST_TRAPDOOR_ROUTE_ATTEMPT =
            Registry.register(
                    BuiltInRegistries.MEMORY_MODULE_TYPE,
                    id("last_trapdoor_route_attempt"),
                    new MemoryModuleType<>(Optional.empty())
            );
    public static final SensorType<OpenTrapdoorSensor> OPEN_TRAPDOOR_SENSOR =
            Registry.register(
                    BuiltInRegistries.SENSOR_TYPE,
                    id("open_trapdoor"),
                    new SensorType<>(OpenTrapdoorSensor::new)
            );

    private TrapdoorAwareness() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        ServerEntityEvents.ENTITY_LOAD.register(TrapdoorAwareness::onEntityLoad);
    }

    private static void onEntityLoad(Entity entity, ServerLevel level) {
        if (!(entity instanceof Mob mob)) {
            return;
        }

        TrapdoorAwarenessAccess access = (TrapdoorAwarenessAccess) mob;
        boolean eligible = isEligible(mob);
        if (!eligible) {
            access.smartAnimals$setTrapdoorAwareness(true, false);
            access.smartAnimals$setTrapdoorAwarenessRollVersion(ROLL_VERSION);
            return;
        }
        if (!access.smartAnimals$isTrapdoorAwarenessInitialized()
                || access.smartAnimals$getTrapdoorAwarenessRollVersion() < ROLL_VERSION) {
            access.smartAnimals$setTrapdoorAwareness(
                    true,
                    TrapdoorAwarenessChance.isSuccessfulRoll(mob.getRandom().nextDouble())
            );
            access.smartAnimals$setTrapdoorAwarenessRollVersion(ROLL_VERSION);
        }
        if (!access.smartAnimals$hasTrapdoorAwareness()) {
            return;
        }

        Brain<?> brain = mob.getBrain();
        if (brain.isBrainDead()) {
            return;
        }
        installBrainComponents(brain, mob);
    }

    public static boolean hasAwareness(Mob mob) {
        return mob instanceof TrapdoorAwarenessAccess access
                && access.smartAnimals$isTrapdoorAwarenessInitialized()
                && access.smartAnimals$hasTrapdoorAwareness();
    }

    public static boolean isEligible(Mob mob) {
        return !(mob.getNavigation() instanceof FlyingPathNavigation)
                && !(mob.getMoveControl() instanceof FlyingMoveControl)
                && !BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(mob.getType())
                        .is(ConventionalEntityTypeTags.BOSSES);
    }

    public static boolean isOpenTrapdoor(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.TRAPDOORS)
                && state.hasProperty(TrapDoorBlock.OPEN)
                && state.getValue(TrapDoorBlock.OPEN);
    }

    public static boolean isOutsideDetectionRadius(Mob mob, int x, int y, int z) {
        int dx = mob.getBlockX() - x;
        int dy = mob.getBlockY() - y;
        int dz = mob.getBlockZ() - z;
        return dx * dx + dy * dy + dz * dz > DETECTION_RADIUS * DETECTION_RADIUS;
    }

    public static boolean pathCrossesOpenTrapdoor(Level level, Mob mob, Path path) {
        return pathCrossesOpenTrapdoor(level, mob, path, path.getNodeCount());
    }

    public static boolean nextPathNodesCrossOpenTrapdoor(Level level, Mob mob, Path path, int nodesToCheck) {
        return pathCrossesOpenTrapdoor(level, mob, path, nodesToCheck);
    }

    private static boolean pathCrossesOpenTrapdoor(Level level, Mob mob, Path path, int nodesToCheck) {
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + nodesToCheck);
        for (int i = path.getNextNodeIndex(); i < end; i++) {
            Node node = path.getNode(i);
            if (isOpenTrapdoorAt(level, mob, position, node.x, node.y, node.z)
                    || isOpenTrapdoorAt(level, mob, position, node.x, node.y - 1, node.z)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOpenTrapdoorAt(
            Level level, Mob mob, BlockPos.MutableBlockPos position, int x, int y, int z) {
        if (isOutsideDetectionRadius(mob, x, y, z)) {
            return false;
        }
        position.set(x, y, z);
        if (!level.isLoaded(position)) {
            return false;
        }
        return isOpenTrapdoor(level.getBlockState(position));
    }

    private static <E extends LivingEntity> void installBrainComponents(Brain<E> brain, Mob mob) {
        Map<SensorType<? extends Sensor<? super LivingEntity>>, Sensor<? super LivingEntity>> sensors =
                ((BrainSensorAccessor) brain).smartAnimals$getSensors();
        if (sensors.containsKey(OPEN_TRAPDOOR_SENSOR)) {
            return;
        }

        OpenTrapdoorSensor sensor = new OpenTrapdoorSensor();
        sensor.randomlyDelayStart(mob.getRandom());
        sensors.put(OPEN_TRAPDOOR_SENSOR, sensor);

        Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> requirements =
                ((BrainActivityRequirementsAccessor) brain).smartAnimals$getActivityRequirements();
        Set<Pair<MemoryModuleType<?>, MemoryStatus>> coreRequirements =
                requirements.getOrDefault(Activity.CORE, Set.of());
        brain.addActivity(
                Activity.CORE,
                ImmutableList.of(Pair.of(0, new TrapdoorAvoidanceBehavior())),
                coreRequirements,
                Set.of()
        );
    }

    private static Identifier id(String path) {
        return Objects.requireNonNull(Identifier.tryBuild("smartanimals", path));
    }

    public record RouteAttempt(BlockPos trapdoor, BlockPos target) {
    }
}
