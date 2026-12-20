package com.smartanimals.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.monster.zombie.Zombie;

import java.util.Arrays;
import java.util.EnumSet;

public class UndeadSunShelterGoal extends Goal {

    private final Zombie zombie;
    private final Skeleton skeleton;

    private static final int SEARCH_RADIUS = 12;
    private static final int CHECK_INTERVAL = 80;
    private static final int FAILED_SEARCH_INTERVAL = 20;
    private static final int INITIAL_SCAN_STAGGER_TICKS = 10;

    static final long[] SHELTER_SCAN_ORDER = createShelterScanOrder();

    private static final double SHELTER_SPEED = 1.0D;

    private final BlockPos.MutableBlockPos shelterScanPos = new BlockPos.MutableBlockPos();
    private final NavigationRepath<BlockPos> repath = new NavigationRepath<>();

    private static final double ZOMBIE_SHELTER_RADIUS = 3.0D;

    private BlockPos shelterPos;

    private int checkCooldown;

    private boolean insideShelter;

    private static final int SHELTER_STUCK_TICKS = 120;
    private BlockPos lastTravelPos;
    private int stuckTicks;

    public UndeadSunShelterGoal(Zombie zombie) {

        this.zombie = zombie;
        this.skeleton = null;
        this.checkCooldown = zombie.getRandom().nextInt(INITIAL_SCAN_STAGGER_TICKS);

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );
    }

    public UndeadSunShelterGoal(Skeleton skeleton) {

        this.zombie = null;
        this.skeleton = skeleton;
        this.checkCooldown = skeleton.getRandom().nextInt(INITIAL_SCAN_STAGGER_TICKS);

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );
    }

    private Mob getMob() {

        if (this.zombie != null) {
            return this.zombie;
        }

        return this.skeleton;
    }

    private boolean isDay() {

        Mob mob = getMob();

        return mob.level().isBrightOutside();
    }

    private boolean hasHelmet() {

        Mob mob = getMob();

        return !mob.getItemBySlot(
                EquipmentSlot.HEAD
        ).isEmpty();
    }

    private boolean isSpaceFree(BlockPos.MutableBlockPos pos) {

        Mob mob = getMob();
        Level level = mob.level();
        int y = pos.getY();

        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {

            return false;
        }

        pos.setY(y + 1);
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {

            return false;
        }

        pos.setY(y - 1);
        if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {

            return false;
        }

        pos.setY(y);
        return true;
    }

    private boolean hasRoof(BlockPos.MutableBlockPos pos) {

        Mob mob = getMob();
        Level level = mob.level();
        int y = pos.getY();

        pos.setY(y + 2);
        if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {

            return false;
        }

        pos.setY(y + 3);
        if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {

            return false;
        }

        pos.setY(y);
        return true;
    }

    private boolean isSheltered(BlockPos pos) {
        BlockPos.MutableBlockPos scanPos = shelterScanPos.set(pos);
        if (!getMob().level().isLoaded(scanPos)) {
            return false;
        }

        if (!isSpaceFree(scanPos)) {
            return false;
        }

        if (!hasRoof(scanPos)) {
            return false;
        }

        Mob mob = getMob();

        if (mob.level().canSeeSky(scanPos)) {
            return false;
        }

        return true;
    }

    private boolean canReach(BlockPos pos) {

        Mob mob = getMob();

        var path =
                mob.getNavigation().createPath(
                        pos,
                        0
                );

        return path != null
                && path.canReach();
    }

    private static long[] createShelterScanOrder() {
        long[] offsets = new long[3125];
        int size = 0;
        int index = 0;
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    int distSqr = x * x + y * y + z * z;
                    if (distSqr <= SEARCH_RADIUS * SEARCH_RADIUS) {
                        long key = ((long) (1024 - distSqr) << 32)
                                | ((long) index << 14)
                                | ((x + 16) << 9)
                                | ((y + 4) << 5)
                                | (z + 16);
                        offsets[size++] = key;
                    }
                    index++;
                }
            }
        }
        long[] packed = Arrays.copyOf(offsets, size);
        Arrays.sort(packed);
        return packed;
    }

    static int shelterOffsetX(long packed) {
        return (int) ((packed >> 9) & 0x1FL) - 16;
    }

    static int shelterOffsetY(long packed) {
        return (int) ((packed >> 5) & 0xFL) - 4;
    }

    static int shelterOffsetZ(long packed) {
        return (int) (packed & 0x1FL) - 16;
    }

    private BlockPos findNearestShelter() {

        Mob mob = getMob();
        Level level = mob.level();

        BlockPos origin =
                mob.blockPosition();
        BlockPos.MutableBlockPos candidate = shelterScanPos;

        for (long packed : SHELTER_SCAN_ORDER) {

            candidate.set(
                    origin.getX() + shelterOffsetX(packed),
                    origin.getY() + shelterOffsetY(packed),
                    origin.getZ() + shelterOffsetZ(packed)
            );

            if (!level.isLoaded(candidate)) {
                continue;
            }

            if (!isSpaceFree(candidate)) {
                continue;
            }

            if (!hasRoof(candidate)) {
                continue;
            }

            if (level.canSeeSky(candidate)) {

                continue;
            }

            BlockPos shelter = candidate.immutable();
            if (!canReach(shelter)) {
                continue;
            }

            return shelter;
        }

        return null;
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.UNDEAD_SUN_SHELTER)) {
            return false;
        }

        Mob mob = getMob();
        if (mob instanceof Stray
                || mob instanceof Zombie zombie
                && com.smartanimals.entity.WinterZombieCompat.isWinterZombie(zombie)) {
            return false;
        }

        if (!isDay()) {
            return false;
        }

        if (hasHelmet()) {
            return false;
        }

        if (mob.getTarget() != null) {
            return false;
        }

        if (!mob.level().canSeeSky(mob.blockPosition())) {
            return false;
        }

        if (isSheltered(
                mob.blockPosition())) {

            this.shelterPos =
                    mob.blockPosition();

            this.insideShelter = true;

            this.setFlags(
                    EnumSet.noneOf(
                            Flag.class
                    )
            );

            return true;
        }

        if (this.checkCooldown > 0) {
            this.checkCooldown--;
            return false;
        }
        this.shelterPos =
                findNearestShelter();

        if (this.shelterPos == null) {
            this.checkCooldown = FAILED_SEARCH_INTERVAL;
            return false;
        }
        this.checkCooldown = CHECK_INTERVAL;

        this.insideShelter = false;

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );

        this.checkCooldown =
                CHECK_INTERVAL;

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.UNDEAD_SUN_SHELTER)) {
            return false;
        }

        if (!isDay()) {
            return false;
        }

        if (hasHelmet()) {
            return false;
        }

        Mob mob = getMob();

        if (mob.getTarget() != null) {
            return false;
        }

        if (this.skeleton != null) {

            if (isSheltered(
                    mob.blockPosition())) {

                return false;
            }

            return this.shelterPos != null
                    && makeTravelProgress(mob);
        }

        if (this.zombie != null) {

            if (!this.insideShelter) {
                return this.shelterPos != null
                        && makeTravelProgress(mob);
            }

            return mob.level().canSeeSky(mob.blockPosition());
        }

        return false;
    }

    private boolean makeTravelProgress(Mob mob) {
        BlockPos pos = mob.blockPosition();
        if (this.lastTravelPos == null
                || !pos.equals(this.lastTravelPos)) {
            this.lastTravelPos = pos;
            this.stuckTicks = 0;
            return true;
        }
        return ++this.stuckTicks <= SHELTER_STUCK_TICKS;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.zombie, com.smartanimals.mechanics.Mechanic.UNDEAD_SUN_SHELTER);

        Mob mob = getMob();

        this.repath.reset();
        this.checkCooldown =
                CHECK_INTERVAL;
        this.lastTravelPos = mob.blockPosition();
        this.stuckTicks = 0;

        if (isSheltered(
                mob.blockPosition())) {

            this.insideShelter = true;

            this.setFlags(
                    EnumSet.noneOf(
                            Flag.class
                    )
            );

            mob.getNavigation().stop();

            return;
        }

        this.insideShelter = false;

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );

        moveToShelter();
    }

    @Override
    public void tick() {

        Mob mob = getMob();

        if (this.zombie != null) {

            if (!this.insideShelter
                    && isSheltered(
                            mob.blockPosition())) {

                this.insideShelter = true;

                this.setFlags(
                        EnumSet.noneOf(
                                Flag.class
                        )
                );

                mob.getNavigation().stop();

                return;
            }

            if (!this.insideShelter) {

                if (this.checkCooldown > 0) {
                    this.checkCooldown--;
                }

                if (this.checkCooldown <= 0) {

                    if (this.shelterPos != null
                            && isSheltered(
                                    this.shelterPos)) {
                        this.checkCooldown = CHECK_INTERVAL;
                        moveToShelter();

                    } else {
                        BlockPos newShelter =
                                findNearestShelter();

                        if (newShelter != null) {
                            this.checkCooldown = CHECK_INTERVAL;
                            this.shelterPos =
                                    newShelter;

                            moveToShelter();
                        } else {
                            this.checkCooldown = FAILED_SEARCH_INTERVAL;
                        }
                    }
                }

                if (mob.getNavigation().isDone()
                        && this.shelterPos != null) {

                    moveToShelter();
                }

                return;
            }

            if (this.shelterPos != null) {

                double distance =
                        mob.blockPosition()
                                .distSqr(
                                        this.shelterPos
                                );

                if (distance >
                        ZOMBIE_SHELTER_RADIUS
                                * ZOMBIE_SHELTER_RADIUS) {

                    this.insideShelter = false;

                    this.setFlags(
                            EnumSet.of(
                                    Flag.MOVE
                            )
                    );

                    moveToShelter();
                }
            }

            return;
        }

        if (this.skeleton != null) {

            if (isSheltered(
                    mob.blockPosition())) {

                mob.getNavigation().stop();

                return;
            }

            if (this.checkCooldown > 0) {
                this.checkCooldown--;
            }

            if (this.checkCooldown <= 0) {

                if (this.shelterPos != null
                        && isSheltered(
                                this.shelterPos)) {
                    this.checkCooldown = CHECK_INTERVAL;
                    moveToShelter();

                } else {

                    BlockPos newShelter =
                            findNearestShelter();

                    if (newShelter != null) {
                        this.checkCooldown = CHECK_INTERVAL;
                        this.shelterPos =
                                newShelter;

                        moveToShelter();
                    } else {
                        this.checkCooldown = FAILED_SEARCH_INTERVAL;
                    }
                }
            }

            if (mob.getNavigation().isDone()
                    && this.shelterPos != null) {

                moveToShelter();
            }
        }
    }

    private void moveToShelter() {

        if (this.shelterPos == null) {
            return;
        }

        Mob mob = getMob();
        if (!this.repath.shouldRepath(
                this.shelterPos, mob.level().getGameTime(), mob.getNavigation())) {
            return;
        }

        mob.getNavigation().moveTo(
                this.shelterPos.getX() + 0.5D,
                this.shelterPos.getY(),
                this.shelterPos.getZ() + 0.5D,
                SHELTER_SPEED
        );
    }

    @Override
    public void stop() {

        Mob mob = getMob();

        mob.getNavigation().stop();

        this.shelterPos = null;
        this.repath.reset();

        this.checkCooldown = getMob().getRandom().nextInt(INITIAL_SCAN_STAGGER_TICKS);

        this.insideShelter = false;
        this.lastTravelPos = null;
        this.stuckTicks = 0;

        this.setFlags(
                EnumSet.of(
                        Flag.MOVE
                )
        );
    }
}

