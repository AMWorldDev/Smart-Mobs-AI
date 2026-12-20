package com.smartanimals.mixin;

import com.smartanimals.config.BreezeConfig;
import com.smartanimals.entity.BreezeState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Mob.class)
public class BreezeBehaviorMixin {

    private static final Direction[] HORIZONTAL = {
            Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH
    };

    private static final int SURFACE_NONE = 0;
    private static final int SURFACE_CEILING = 1;
    private static final int SURFACE_WALL = 2;

    private static final int SURFACE_JUMP_OFF = 3;

    private static final int PHASE_GROUND = 0;
    private static final int PHASE_DWELL = 1;
    private static final int PHASE_DESCEND = 2;

    private static final float MAX_TURN_PER_TICK = 16.0F;

    private int smartAnimals$climbTimer;
    private int smartAnimals$climbPhase;
    private int smartAnimals$jumpOffTicks;
    private int smartAnimals$climbCooldown;
    private int smartAnimals$shotCooldown;
    private int smartAnimals$decoyCooldown;
    private int smartAnimals$decoyLife;
    private int smartAnimals$decoyWanderTimer;
    private int smartAnimals$decoyThrowCooldown;
    private double smartAnimals$decoyHeading;
    private double smartAnimals$climbCeilingY;
    private double smartAnimals$wallPushX;
    private double smartAnimals$wallPushZ;
    private int smartAnimals$climbMode;
    private boolean smartAnimals$wasClimbing;

    @Inject(
            method = "serverAiStep",
            at = @At("TAIL")
    )
    private void smartAnimals$behaviours(CallbackInfo ci) {
        if (!((Object) this instanceof Breeze self)) {
            return;
        }
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }

        if (BreezeState.isDecoy(self)) {
            smartAnimals$tickDecoy(level, self);
            return;
        }

        if (smartAnimals$shotCooldown > 0) {
            smartAnimals$shotCooldown--;
        }
        if (smartAnimals$decoyCooldown > 0) {
            smartAnimals$decoyCooldown--;
        }

        LivingEntity target = self.getTarget();
        boolean hasTarget = target != null && target.isAlive();

        smartAnimals$handleClimb(level, self, target, hasTarget);

        if (hasTarget) {

            if (smartAnimals$climbPhase == PHASE_GROUND) {
                smartAnimals$tryRicochetShot(level, self, target);
            } else {
                smartAnimals$clingShot(level, self, target);
            }
            smartAnimals$maybeSpawnDecoys(level, self);
        }
    }

    private void smartAnimals$tickDecoy(ServerLevel level, Breeze self) {

        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.BREEZE_CLONE)) {
            level.sendParticles(
                    ParticleTypes.POOF,
                    self.getX(),
                    self.getEyeY(),
                    self.getZ(),
                    10,
                    0.3D,
                    0.4D,
                    0.3D,
                    0.02D
            );
            self.discard();
            return;
        }
        self.setNoGravity(false);
        smartAnimals$decoyLife++;

        if (--smartAnimals$decoyWanderTimer <= 0) {
            smartAnimals$decoyWanderTimer = 40 + self.getRandom().nextInt(60);
            smartAnimals$decoyHeading = self.getRandom().nextDouble() * Math.PI * 2.0D;
        }

        double hx = Math.cos(smartAnimals$decoyHeading) * BreezeConfig.BREEZE_DECOY_WALK_SPEED;
        double hz = Math.sin(smartAnimals$decoyHeading) * BreezeConfig.BREEZE_DECOY_WALK_SPEED;

        Vec3 motion = self.getDeltaMovement();
        double vy = motion.y;

        if (self.onGround()
                && self.getRandom().nextFloat() < BreezeConfig.BREEZE_DECOY_JUMP_CHANCE) {
            vy = BreezeConfig.BREEZE_DECOY_JUMP_STRENGTH;
            smartAnimals$decoyHeading = self.getRandom().nextDouble() * Math.PI * 2.0D;
        }

        self.getMoveControl().setWantedPosition(
                self.getX() + hx * 10,
                self.getY(),
                self.getZ() + hz * 10,
                BreezeConfig.BREEZE_DECOY_WALK_SPEED
        );

        self.setDeltaMovement(hx, vy, hz);

        self.setYRot((float) Math.toDegrees(Math.atan2(hz, hx)) - 90.0F);
        self.yBodyRot = self.getYRot();
        self.yHeadRot = self.getYRot();

        if (--smartAnimals$decoyThrowCooldown <= 0) {
            smartAnimals$decoyThrowCooldown = BreezeConfig.BREEZE_DECOY_THROW_COOLDOWN;
            if (self.getRandom().nextFloat() < BreezeConfig.BREEZE_DECOY_THROW_CHANCE) {
                smartAnimals$decoyThrowCharge(level, self);
            }
        }

        if (smartAnimals$decoyLife >= BreezeConfig.BREEZE_DECOY_LIFETIME_TICKS) {
            level.sendParticles(
                    ParticleTypes.POOF,
                    self.getX(),
                    self.getEyeY(),
                    self.getZ(),
                    10,
                    0.3D,
                    0.4D,
                    0.3D,
                    0.02D
            );
            self.discard();
        }
    }

    private void smartAnimals$decoyThrowCharge(ServerLevel level, Breeze self) {
        AABB scan = self.getBoundingBox().inflate(16.0D);
        List<ServerPlayer> players = level.getEntitiesOfClass(
                ServerPlayer.class, scan, p -> p.isAlive() && !p.isSpectator());
        if (players.isEmpty()) {
            return;
        }

        ServerPlayer nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double d = self.distanceToSqr(player);
            if (d < bestDist) {
                bestDist = d;
                nearest = player;
            }
        }
        if (nearest == null) {
            return;
        }

        Vec3 eye = new Vec3(self.getX(), self.getEyeY(), self.getZ());
        Vec3 aim = new Vec3(nearest.getX(), nearest.getEyeY(), nearest.getZ()).subtract(eye);
        double len = aim.length();
        if (len < 1.0E-3D) {
            return;
        }
        Vec3 dir = aim.scale(BreezeConfig.BREEZE_DECOY_CHARGE_SPEED / len);

        WindCharge charge = new WindCharge(level, self.getX(), self.getEyeY(), self.getZ(), dir);
        charge.setOwner(self);

        charge.shoot(
                dir.x,
                dir.y,
                dir.z,
                (float) BreezeConfig.BREEZE_DECOY_CHARGE_SPEED,
                0.0F
        );
        level.addFreshEntity(charge);
    }

    private void smartAnimals$maybeSpawnDecoys(ServerLevel level, Breeze self) {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.BREEZE_CLONE)) {
            return;
        }
        if (smartAnimals$decoyCooldown > 0) {
            return;
        }
        smartAnimals$decoyCooldown = BreezeConfig.BREEZE_DECOY_SPAWN_COOLDOWN;

        if (self.getRandom().nextFloat() >= BreezeConfig.BREEZE_DECOY_SPAWN_CHANCE) {
            return;
        }

        int capacity = BreezeConfig.BREEZE_DECOY_CLUSTER_MAX - smartAnimals$countClusterDecoys(level, self);
        if (capacity <= 0) {
            return;
        }

        int toSpawn = Math.min(BreezeConfig.BREEZE_DECOY_COUNT, capacity);
        for (int i = 0; i < toSpawn; i++) {
            Breeze decoy = EntityTypes.BREEZE.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (decoy == null) {
                continue;
            }

            double angle = self.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = BreezeConfig.BREEZE_DECOY_SPAWN_RADIUS
                    * (0.5D + 0.5D * self.getRandom().nextDouble());

            decoy.setPos(
                    self.getX() + Math.cos(angle) * radius,
                    self.getY(),
                    self.getZ() + Math.sin(angle) * radius
            );
            BreezeState.setDecoy(decoy, true);
            level.addFreshEntity(decoy);
        }
    }

    private int smartAnimals$countClusterDecoys(ServerLevel level, Breeze self) {
        AABB area = self.getBoundingBox().inflate(BreezeConfig.BREEZE_DECOY_CLUSTER_RADIUS);
        int count = 0;
        for (Breeze breeze : level.getEntitiesOfClass(Breeze.class, area)) {
            if (breeze.isAlive() && BreezeState.isDecoy(breeze)) {
                count++;
            }
        }
        return count;
    }

    private void smartAnimals$handleClimb(
            ServerLevel level, Breeze self, LivingEntity target, boolean hasTarget) {

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.BREEZE_CLING)) {

            if (smartAnimals$climbPhase != PHASE_GROUND || smartAnimals$jumpOffTicks > 0) {
                smartAnimals$endCling(self);
            }
            return;
        }

        if (smartAnimals$jumpOffTicks > 0) {
            Vec3 glide = self.getDeltaMovement();
            self.setDeltaMovement(
                    glide.x,
                    -BreezeConfig.BREEZE_CLIMB_RISE_SPEED,
                    glide.z
            );
            if (--smartAnimals$jumpOffTicks == 0) {
                smartAnimals$endCling(self);
            }
            return;
        }

        if (smartAnimals$climbPhase == PHASE_DWELL) {
            if (--smartAnimals$climbTimer <= 0) {
                smartAnimals$startDescent(self);
                return;
            }
            if (!smartAnimals$clingMotion(level, self, target, false)) {
                smartAnimals$endCling(self);
            }
            return;
        }

        if (smartAnimals$climbPhase == PHASE_DESCEND) {

            if (smartAnimals$climbMode != SURFACE_WALL) {
                smartAnimals$jumpOffCeiling(self);
                return;
            }
            if (!smartAnimals$clingMotion(level, self, target, true)) {
                boolean stoodOnFloor = self.onGround();
                smartAnimals$endCling(self);

                if (stoodOnFloor) {
                    smartAnimals$wasClimbing = false;
                }
            }
            return;
        }

        if (smartAnimals$wasClimbing) {
            if (self.onGround()) {
                smartAnimals$wasClimbing = false;
                smartAnimals$landingShockwave(level, self);
            }
            return;
        }

        smartAnimals$maybeStartClimb(level, self, target, hasTarget);
    }

    private void smartAnimals$maybeStartClimb(
            ServerLevel level, Breeze self, LivingEntity target, boolean hasTarget) {

        if (smartAnimals$climbCooldown > 0) {
            smartAnimals$climbCooldown--;
            return;
        }
        smartAnimals$climbCooldown = BreezeConfig.BREEZE_CLIMB_COOLDOWN;

        double triggerRange = BreezeConfig.BREEZE_CLIMB_TRIGGER_RANGE;
        if (!hasTarget
                || !self.onGround()
                || self.distanceToSqr(target) > triggerRange * triggerRange
                || self.getRandom().nextFloat() >= BreezeConfig.BREEZE_CLIMB_CHANCE) {
            return;
        }

        int ceilingY = smartAnimals$findCeiling(level, self);
        if (ceilingY >= 0) {
            smartAnimals$clingToCeiling(self, ceilingY);
            smartAnimals$startClimb(self);
            return;
        }

        if (smartAnimals$findWall(level, self)) {
            smartAnimals$clingToWall(self);
            smartAnimals$startClimb(self);
        }
    }

    private void smartAnimals$startClimb(Breeze self) {
        com.smartanimals.mechanics.Mechanics.witness(
                self,
                com.smartanimals.mechanics.Mechanic.BREEZE_CLING
        );
        self.setNoGravity(true);
        smartAnimals$climbPhase = PHASE_DWELL;
        smartAnimals$climbTimer = BreezeConfig.BREEZE_CLIMB_DURATION_TICKS;
    }

    private void smartAnimals$clingToWall(Breeze self) {
        smartAnimals$climbMode = SURFACE_WALL;
        BreezeState.setClimbMode(self, SURFACE_WALL);
    }

    private void smartAnimals$clingToCeiling(Breeze self, int ceilingY) {
        smartAnimals$climbMode = SURFACE_CEILING;
        BreezeState.setClimbMode(self, SURFACE_CEILING);
        smartAnimals$climbCeilingY = ceilingY;
    }

    private void smartAnimals$startDescent(Breeze self) {
        if (smartAnimals$climbMode == SURFACE_WALL) {
            smartAnimals$climbPhase = PHASE_DESCEND;
            return;
        }
        smartAnimals$jumpOffCeiling(self);
    }

    private void smartAnimals$jumpOffCeiling(Breeze self) {
        smartAnimals$climbPhase = PHASE_GROUND;
        smartAnimals$climbTimer = 0;
        smartAnimals$climbMode = SURFACE_JUMP_OFF;
        BreezeState.setClimbMode(self, SURFACE_JUMP_OFF);

        Vec3 motion = self.getDeltaMovement();
        self.setDeltaMovement(motion.x, -BreezeConfig.BREEZE_CLIMB_RISE_SPEED, motion.z);
        smartAnimals$jumpOffTicks = BreezeConfig.BREEZE_CLIMB_JUMP_OFF_TICKS;
    }

    private void smartAnimals$endCling(Breeze self) {
        smartAnimals$climbPhase = PHASE_GROUND;
        smartAnimals$climbTimer = 0;
        smartAnimals$jumpOffTicks = 0;
        smartAnimals$climbMode = SURFACE_NONE;
        BreezeState.setClimbMode(self, SURFACE_NONE);
        self.setNoGravity(false);
        smartAnimals$wasClimbing = true;
    }

    private boolean smartAnimals$clingMotion(
            ServerLevel level, Breeze self, LivingEntity target, boolean descending) {

        for (int attempt = 0; attempt < 2; attempt++) {
            if (smartAnimals$climbMode == SURFACE_WALL) {
                if (smartAnimals$isAgainstWall(level, self)) {

                    if (descending && self.onGround()) {
                        return false;
                    }
                    smartAnimals$wallMotion(level, self, target, descending);
                    return true;
                }

                if (!smartAnimals$reacquireSurface(level, self)) {
                    return false;
                }
                if (smartAnimals$climbMode == SURFACE_WALL) {
                    smartAnimals$leapToWall(self);
                    return true;
                }
                continue;
            }

            if (smartAnimals$climbMode == SURFACE_CEILING) {
                if (smartAnimals$isSolid(level, smartAnimals$blockAboveHead(self))) {
                    smartAnimals$ceilingMotion(self, target);
                    return true;
                }
                if (!smartAnimals$reacquireSurface(level, self)) {
                    return false;
                }
                continue;
            }

            return false;
        }

        return false;
    }

    private void smartAnimals$leapToWall(Breeze self) {
        self.setDeltaMovement(
                smartAnimals$wallPushX * BreezeConfig.BREEZE_CLIMB_RISE_SPEED,
                0.0D,
                smartAnimals$wallPushZ * BreezeConfig.BREEZE_CLIMB_RISE_SPEED
        );
        smartAnimals$faceAlongSurface(self, smartAnimals$wallPushX, smartAnimals$wallPushZ);
    }

    private void smartAnimals$wallMotion(
            ServerLevel level, Breeze self, LivingEntity target, boolean descending) {

        double nx = smartAnimals$wallPushX;
        double nz = smartAnimals$wallPushZ;

        double vx = nx * BreezeConfig.BREEZE_SURFACE_PUSH;
        double vz = nz * BreezeConfig.BREEZE_SURFACE_PUSH;
        double vy = 0.0D;

        if (descending) {
            self.setDeltaMovement(vx, -BreezeConfig.BREEZE_WALL_CLIMB_SPEED, vz);
            smartAnimals$faceAlongSurface(self, nx, nz);
            return;
        }

        if (target != null) {
            double rise = (target.getY() + target.getBbHeight() * 0.5D)
                    - (self.getY() + self.getBbHeight() * 0.5D);

            if (rise < -1.2D) {
                vy = -BreezeConfig.BREEZE_WALL_CLIMB_SPEED;
            } else {
                vy = BreezeConfig.BREEZE_WALL_CLIMB_SPEED;
            }

            double tx = -nz;
            double tz = nx;
            double dx = target.getX() - self.getX();
            double dz = target.getZ() - self.getZ();
            double slide = Math.signum(dx * tx + dz * tz)
                    * BreezeConfig.BREEZE_CLIMB_DRIFT_SPEED;
            vx += tx * slide;
            vz += tz * slide;
        } else {
            vy = BreezeConfig.BREEZE_WALL_CLIMB_SPEED;
        }

        if (vy > 0.0D
                && !smartAnimals$isSolid(level, self.blockPosition().offset((int) nx, 1, (int) nz))) {
            vy = 0.0D;
        }
        if (vy < 0.0D && self.onGround()) {
            vy = 0.0D;
        }

        self.setDeltaMovement(vx, vy, vz);
        smartAnimals$faceAlongSurface(self, nx, nz);
    }

    private void smartAnimals$ceilingMotion(Breeze self, LivingEntity target) {
        double vy = self.getY() + self.getBbHeight() < smartAnimals$climbCeilingY - 0.02D
                ? BreezeConfig.BREEZE_CLIMB_RISE_SPEED
                : 0.0D;

        double vx = 0.0D;
        double vz = 0.0D;
        double faceX = 0.0D;
        double faceZ = 0.0D;

        if (target != null) {
            double dx = target.getX() - self.getX();
            double dz = target.getZ() - self.getZ();
            double dist = Math.hypot(dx, dz);
            if (dist > 1.5D) {
                vx = (dx / dist) * BreezeConfig.BREEZE_CLIMB_DRIFT_SPEED;
                vz = (dz / dist) * BreezeConfig.BREEZE_CLIMB_DRIFT_SPEED;
                faceX = dx / dist;
                faceZ = dz / dist;
            }
        }

        self.setDeltaMovement(vx, vy, vz);
        smartAnimals$faceAlongSurface(self, faceX, faceZ);
    }

    private boolean smartAnimals$reacquireSurface(ServerLevel level, Breeze self) {

        if (smartAnimals$climbMode == SURFACE_WALL
                && smartAnimals$faceContinues(level, self)) {
            return true;
        }

        if (smartAnimals$findWall(level, self)) {
            smartAnimals$clingToWall(self);
            return true;
        }

        int ceilingY = smartAnimals$findCeiling(level, self);
        if (ceilingY >= 0) {
            smartAnimals$clingToCeiling(self, ceilingY);
            return true;
        }

        return false;
    }

    private boolean smartAnimals$faceContinues(ServerLevel level, Breeze self) {
        if (smartAnimals$wallPushX == 0.0D && smartAnimals$wallPushZ == 0.0D) {
            return false;
        }

        BlockPos base = BlockPos.containing(
                self.getX(),
                self.getY() + self.getBbHeight() * 0.5D,
                self.getZ()
        );
        int reach = (int) Math.ceil(BreezeConfig.BREEZE_SURFACE_HORIZONTAL_REACH);

        for (int step = 1; step <= reach; step++) {
            if (smartAnimals$isSolid(level, base.offset(
                    (int) (smartAnimals$wallPushX * step),
                    0,
                    (int) (smartAnimals$wallPushZ * step)))) {
                return true;
            }
        }

        return false;
    }

    private boolean smartAnimals$isAgainstWall(ServerLevel level, Breeze self) {
        double out = self.getBbWidth() * 0.5D + 0.3D;
        return smartAnimals$solidInFront(level, self, out)
                || smartAnimals$solidInFront(level, self, out + 1.0D);
    }

    private boolean smartAnimals$solidInFront(ServerLevel level, Breeze self, double out) {
        BlockPos pos = BlockPos.containing(
                self.getX() + smartAnimals$wallPushX * out,
                self.getY() + self.getBbHeight() * 0.5D,
                self.getZ() + smartAnimals$wallPushZ * out
        );
        return smartAnimals$isSolid(level, pos);
    }

    private BlockPos smartAnimals$blockAboveHead(Breeze self) {
        return BlockPos.containing(
                self.getX(),
                self.getY() + self.getBbHeight() + 0.1D,
                self.getZ()
        );
    }

    private void smartAnimals$faceAlongSurface(Breeze self, double dirX, double dirZ) {
        if (dirX == 0.0D && dirZ == 0.0D) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-dirX, dirZ));

        float yawDelta = Mth.wrapDegrees(yaw - self.getYRot());
        float turned = self.getYRot() + Math.max(
                -MAX_TURN_PER_TICK, Math.min(MAX_TURN_PER_TICK, yawDelta));

        self.setYRot(turned);
        self.setXRot(0.0F);
        self.yBodyRot = turned;
        self.yHeadRot = turned;
    }

    private boolean smartAnimals$findWall(ServerLevel level, Breeze self) {
        BlockPos base = BlockPos.containing(
                self.getX(),
                self.getY() + self.getBbHeight() * 0.5D,
                self.getZ()
        );
        int reach = (int) Math.ceil(BreezeConfig.BREEZE_SURFACE_HORIZONTAL_REACH);

        Direction best = null;
        int bestDist = Integer.MAX_VALUE;

        for (Direction dir : HORIZONTAL) {
            for (int step = 1; step <= reach; step++) {
                BlockPos probe = base.relative(dir, step);
                if (smartAnimals$isSolid(level, probe)) {
                    if (step < bestDist) {
                        bestDist = step;
                        best = dir;
                    }
                    break;
                }
            }
        }

        if (best == null) {
            return false;
        }

        smartAnimals$wallPushX = best.getStepX();
        smartAnimals$wallPushZ = best.getStepZ();
        return true;
    }

    private boolean smartAnimals$isSolid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir()
                && ((LegacySolidAccessor) state).smartAnimals$isLegacySolid();
    }

    private int smartAnimals$findCeiling(ServerLevel level, Breeze self) {
        BlockPos base = self.blockPosition();

        for (int offset = 1; offset <= BreezeConfig.BREEZE_CLIMB_MAX_HEIGHT; offset++) {
            BlockPos probe = base.offset(0, offset, 0);
            BlockState state = level.getBlockState(probe);

            if (!state.isAir()) {
                int clearance = offset - 1;
                return clearance >= BreezeConfig.BREEZE_CLIMB_MIN_CLEARANCE ? probe.getY() : -1;
            }
        }

        return -1;
    }

    private void smartAnimals$landingShockwave(ServerLevel level, Breeze self) {
        AABB area = self.getBoundingBox().inflate(BreezeConfig.BREEZE_SHOCKWAVE_RADIUS);
        DamageSource source = self.damageSources().mobAttack(self);

        for (ServerPlayer player : level.getEntitiesOfClass(
                ServerPlayer.class, area, p -> p.isAlive() && !p.isSpectator())) {

            Vec3 dir = player.position().subtract(self.position());
            double horizontal = Math.hypot(dir.x, dir.z);
            if (horizontal < 1.0E-3D) {
                dir = new Vec3(0.0D, 0.0D, 1.0D);
                horizontal = 1.0D;
            }

            double nx = dir.x / horizontal;
            double nz = dir.z / horizontal;

            player.push(
                    nx * BreezeConfig.BREEZE_SHOCKWAVE_KNOCKBACK,
                    BreezeConfig.BREEZE_SHOCKWAVE_UPWARD,
                    nz * BreezeConfig.BREEZE_SHOCKWAVE_KNOCKBACK
            );
            player.hurtServer(level, source, BreezeConfig.BREEZE_SHOCKWAVE_DAMAGE);
        }

        level.sendParticles(
                ParticleTypes.EXPLOSION,
                self.getX(),
                self.getY() + 0.2D,
                self.getZ(),
                3,
                0.6D,
                0.1D,
                0.6D,
                0.0D
        );
    }

    private void smartAnimals$tryRicochetShot(
            ServerLevel level, Breeze self, LivingEntity target) {

        if (smartAnimals$shotCooldown > 0) {
            return;
        }
        double range = BreezeConfig.BREEZE_RICOCHET_SHOT_RANGE;
        if (self.distanceToSqr(target) > range * range) {
            return;
        }
        if (self.getRandom().nextFloat() >= BreezeConfig.BREEZE_RICOCHET_SHOT_CHANCE) {
            return;
        }

        Vec3 aim = smartAnimals$computeBankedAim(level, self, target);
        if (aim == null) {
            return;
        }

        WindCharge charge = new WindCharge(
                level,
                self.getX(),
                self.getEyeY(),
                self.getZ(),
                aim
        );
        charge.setOwner(self);

        charge.shoot(
                aim.x,
                aim.y,
                aim.z,
                (float) BreezeConfig.BREEZE_RICOCHET_SHOT_SPEED,
                0.0F
        );
        level.addFreshEntity(charge);

        smartAnimals$shotCooldown = BreezeConfig.BREEZE_RICOCHET_SHOT_COOLDOWN;
    }

    private void smartAnimals$clingShot(
            ServerLevel level, Breeze self, LivingEntity target) {

        if (smartAnimals$shotCooldown > 0) {
            return;
        }

        Vec3 eye = new Vec3(self.getX(), self.getEyeY(), self.getZ());
        Vec3 aim = new Vec3(
                target.getX(),
                target.getY() + target.getBbHeight() * 0.5D,
                target.getZ()
        ).subtract(eye);

        double len = aim.length();
        if (len < 1.0E-3D) {
            return;
        }

        double speed = BreezeConfig.BREEZE_RICOCHET_SHOT_SPEED;
        WindCharge charge = new WindCharge(
                level,
                eye.x,
                eye.y,
                eye.z,
                aim.scale(speed / len)
        );
        charge.setOwner(self);

        charge.shoot(
                aim.x,
                aim.y,
                aim.z,
                (float) speed,
                0.0F
        );
        level.addFreshEntity(charge);

        smartAnimals$shotCooldown = BreezeConfig.BREEZE_RICOCHET_SHOT_COOLDOWN;
    }

    private Vec3 smartAnimals$computeBankedAim(
            ServerLevel level, Breeze self, LivingEntity target) {

        Vec3 eye = new Vec3(self.getX(), self.getEyeY(), self.getZ());

        int ceilingY = smartAnimals$findCeiling(level, self);
        if (ceilingY > 0) {
            Vec3 mirrored = new Vec3(
                    target.getX(),
                    2.0D * ceilingY - target.getY(),
                    target.getZ()
            );
            Vec3 dir = mirrored.subtract(eye);
            if (dir.y > 0.1D) {
                return smartAnimals$scaled(dir);
            }
        }

        double planeY = self.getY();
        Vec3 mirrored = new Vec3(
                target.getX(),
                2.0D * planeY - target.getY(),
                target.getZ()
        );
        Vec3 dir = mirrored.subtract(eye);
        if (dir.y < -0.1D) {
            return smartAnimals$scaled(dir);
        }

        return null;
    }

    private Vec3 smartAnimals$scaled(Vec3 dir) {
        double len = dir.length();
        if (len < 1.0E-3D) {
            return null;
        }
        double speed = BreezeConfig.BREEZE_RICOCHET_SHOT_SPEED;
        return new Vec3(
                dir.x / len * speed,
                dir.y / len * speed,
                dir.z / len * speed
        );
    }
}
