package com.smartanimals.ai;

import com.smartanimals.config.ZombieWeaponryConfig;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;

import java.util.EnumSet;
import java.util.Set;

public class ZombieMaceAttackGoal extends Goal {

    private final Zombie zombie;
    private final NavigationRepath<LivingEntity> repath = new NavigationRepath<>();

    private static final Set<net.minecraft.world.item.Item> MACES = Set.of(
            Items.MACE
    );

    private static final double SEARCH_RANGE_SQR =
            ZombieWeaponryConfig.MACE_SEARCH_RANGE
                    * ZombieWeaponryConfig.MACE_SEARCH_RANGE;

    private static final double ATTACK_DISTANCE = 2.5D;
    private static final double ATTACK_DISTANCE_SQR =
            ATTACK_DISTANCE * ATTACK_DISTANCE;

    private static final double JUMP_SPEED = 0.35D;
    private static final double JUMP_POWER = 1.2D;
    private static final int RANGED_ATTACK_COOLDOWN_TICKS = 60;

    private static final int MAX_ATTACK_TICKS = 100;

    private int specialTimer = 0;

    private boolean specialCharged = false;

    private int attackCooldown = 0;

    private int lastCooldownTick = Integer.MIN_VALUE;

    private int rangedCooldown = 0;

    private boolean attacking = false;

    private int attackTicks = 0;

    private boolean windBurstLaunched = false;

    private boolean secondHitDone = false;

    private static final int NO_PROGRESS_LIMIT_TICKS = 120;

    private double closestDistanceSqr = Double.MAX_VALUE;

    private int ticksWithoutProgress = 0;

    public ZombieMaceAttackGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_MACE)) {
            return false;
        }

        tickAttackCooldown();
        if (rangedCooldown > 0) {
            rangedCooldown--;
        }
        LivingEntity target = zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (!isHoldingMace()) {
            return false;
        }

        if (attackCooldown > 0) {
            return false;
        }

        if (zombie.distanceToSqr(target) > SEARCH_RANGE_SQR) {
            return false;
        }

        return zombie.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_MACE)) {
            return false;
        }

        LivingEntity target = zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (!isHoldingMace()) {
            return false;
        }

        if (attacking) {
            return attackTicks < MAX_ATTACK_TICKS;
        }

        if (ticksWithoutProgress > NO_PROGRESS_LIMIT_TICKS) {
            return false;
        }

        if (zombie.distanceToSqr(target) > SEARCH_RANGE_SQR) {
            return false;
        }

        return zombie.getSensing().hasLineOfSight(target);
    }

    @Override
    public void start() {
        this.repath.reset();
        specialTimer = 0;
        specialCharged = false;
        attacking = false;
        attackTicks = 0;
        windBurstLaunched = false;
        secondHitDone = false;
        rangedCooldown = 0;
        closestDistanceSqr = Double.MAX_VALUE;
        ticksWithoutProgress = 0;
        if (zombie.getTarget() instanceof net.minecraft.server.level.ServerPlayer player) {
            com.smartanimals.util.GameplayTips.fire(
                    player, "tip.smartmobs.zombie_mace", zombie);
        }
    }

    @Override
    public void stop() {
        this.repath.reset();
        specialTimer = 0;
        specialCharged = false;
        attacking = false;
        attackTicks = 0;
        windBurstLaunched = false;
        secondHitDone = false;
        rangedCooldown = 0;
        zombie.getNavigation().stop();
    }

    @Override
    public void tick() {

        LivingEntity target = zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return;
        }

        zombie.getLookControl().setLookAt(
                target,
                30.0F,
                30.0F
        );

        double distanceSqr = zombie.distanceToSqr(target);

        if (rangedCooldown > 0) {
            rangedCooldown--;
        }

        tickAttackCooldown();

        if (!attacking) {
            if (distanceSqr < closestDistanceSqr - 0.25D) {
                closestDistanceSqr = distanceSqr;
                ticksWithoutProgress = 0;
            } else {
                ticksWithoutProgress++;
            }
        }

        if (attacking) {
            tickAttack(target, distanceSqr);
            return;
        }

        if (!specialCharged) {

            if (distanceSqr > 36.0D
                    && zombie.getSensing().hasLineOfSight(target)
                    && rangedCooldown <= 0) {
                Vec3 underAim = shouldThrowUnderTarget(target)
                        ? underTargetAimPoint(target)
                        : null;
                if (underAim != null) {
                    shootWindChargeTowards(underAim);
                } else {
                    shootWindCharge(target);
                }
                rangedCooldown = RANGED_ATTACK_COOLDOWN_TICKS;
                ticksWithoutProgress = 0;
            }

            if (!zombie.onGround()) {
                specialTimer = 0;
                return;
            }

            if (distanceSqr > 36.0D) {
                if (this.repath.shouldRepath(
                        target, zombie.level().getGameTime(), zombie.getNavigation())) {
                    zombie.getNavigation().moveTo(target, 1.0D);
                }
                specialTimer = 0;
                return;
            }

            if (distanceSqr > 9.0D) {
                if (this.repath.shouldRepath(
                        target, zombie.level().getGameTime(), zombie.getNavigation())) {
                    zombie.getNavigation().moveTo(target, 1.0D);
                }
            } else {
                zombie.getNavigation().stop();
                this.repath.reset();
            }

            if (zombie.onGround()
                    && distanceSqr <= ATTACK_DISTANCE_SQR
                    && attackCooldown <= 0) {
                ticksWithoutProgress = 0;
                target.hurtServer(
                        (ServerLevel) zombie.level(),
                        zombie.damageSources().mobAttack(zombie),
                        3.0F
                );
                zombie.swing(
                        InteractionHand.MAIN_HAND,
                        SwingAnimation.DEFAULT,
                        false
                );
                attackCooldown = 20;
            }

            specialTimer++;

            if (specialTimer >= ZombieWeaponryConfig.MACE_SPECIAL_TIMER_TICKS) {
                specialCharged = true;
                spawnChargeParticles();
            }

            return;
        }

        if (!zombie.onGround()) {
            return;
        }

        spawnSelfWindCharge();

        jumpTowardsTarget(target);

        ticksWithoutProgress = 0;
        attacking = true;
        attackTicks = 0;
    }

    private void tickAttackCooldown() {
        if (zombie.tickCount != lastCooldownTick) {
            lastCooldownTick = zombie.tickCount;
            if (attackCooldown > 0) {
                attackCooldown--;
            }
        }
    }

    private void tickAttack(
            LivingEntity target,
            double distanceSqr) {

        attackTicks++;

        if (!zombie.onGround()) {
            steerTowardsTarget(target);
        }

        boolean falling =
                zombie.getDeltaMovement().y < -0.05D
                        && zombie.fallDistance > 0.0F;

        if (windBurstLaunched && !secondHitDone && falling
                && distanceSqr <= ATTACK_DISTANCE_SQR) {
            performMaceAttack(target, false);
            secondHitDone = true;
            finishAttack();
            return;
        }

        if (!windBurstLaunched && falling
                && distanceSqr <= ATTACK_DISTANCE_SQR) {
            performMaceAttack(target, true);
            if (!windBurstLaunched) {
                finishAttack();
            }
            return;
        }

        double escapeX = zombie.getX() - target.getX();
        double escapeZ = zombie.getZ() - target.getZ();
        if (escapeX * escapeX + escapeZ * escapeZ > SEARCH_RANGE_SQR) {
            finishAttack();
            return;
        }

        if (zombie.onGround() || attackTicks >= MAX_ATTACK_TICKS) {

            if (distanceSqr <= ATTACK_DISTANCE_SQR && !windBurstLaunched) {
                performMaceAttack(target, true);
            }

            if (!windBurstLaunched || secondHitDone) {
                finishAttack();
            }
        }
    }

    private void finishAttack() {
        attacking = false;
        attackTicks = 0;
        specialTimer = 0;
        specialCharged = false;
        windBurstLaunched = false;
        secondHitDone = false;
        attackCooldown =
                ZombieWeaponryConfig.MACE_ATTACK_COOLDOWN_TICKS;
        zombie.getNavigation().stop();
    }

    private void spawnSelfWindCharge() {

        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        WindCharge charge = new WindCharge(
                serverLevel,
                zombie.getX(),
                zombie.getY() + 0.5D,
                zombie.getZ(),
                new Vec3(0.0D, -1.0D, 0.0D)
        );

        charge.setOwner(zombie);
        charge.shoot(0.0D, -1.0D, 0.0D, 1.0F, 0.0F);

        serverLevel.addFreshEntity(charge);
    }

    private boolean shouldThrowUnderTarget(LivingEntity target) {
        Vec3 velocity = target.getDeltaMovement();
        double horizontalSpeedSqr = velocity.x * velocity.x + velocity.z * velocity.z;
        return horizontalSpeedSqr > 0.0025D
                && zombie.getRandom().nextBoolean();
    }

    private Vec3 underTargetAimPoint(LivingEntity target) {
        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return null;
        }

        Vec3 velocity = target.getDeltaMovement();
        double distance = Math.sqrt(zombie.distanceToSqr(target));
        double leadTicks = Math.max(2.0D, Math.min(8.0D, distance * 0.4D))
                + (zombie.getRandom().nextDouble() - 0.5D) * 2.0D;
        Vec3 predicted = target.position().add(
                velocity.x * leadTicks, 0.0D, velocity.z * leadTicks);

        Vec3 rayStart = new Vec3(
                predicted.x, predicted.y + 1.0D, predicted.z);
        Vec3 rayEnd = new Vec3(
                predicted.x, predicted.y - 16.0D, predicted.z);
        net.minecraft.world.phys.BlockHitResult groundHit = serverLevel.clip(
                new net.minecraft.world.level.ClipContext(
                        rayStart, rayEnd,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        zombie));
        if (groundHit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return null;
        }

        if (groundHit.getLocation().y > predicted.y + 0.05D) {
            return null;
        }

        if (predicted.y - groundHit.getLocation().y > 4.0D) {
            return null;
        }

        Vec3 aim = groundHit.getLocation().add(0.0D, -0.5D, 0.0D);

        Vec3 eye = zombie.getEyePosition();
        net.minecraft.world.level.ClipContext context =
                new net.minecraft.world.level.ClipContext(
                        eye, aim,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        zombie);

        net.minecraft.world.phys.BlockHitResult clip =
                serverLevel.clip(context);
        if (clip.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                || !clip.getBlockPos().equals(groundHit.getBlockPos())) {
            return null;
        }
        return aim;
    }

    private void shootWindChargeTowards(Vec3 aimPoint) {
        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 direction = aimPoint.subtract(zombie.getEyePosition()).normalize();

        WindCharge charge = new WindCharge(
                serverLevel,
                zombie.getX(),
                zombie.getEyeY(),
                zombie.getZ(),
                direction
        );
        charge.setOwner(zombie);
        charge.shoot(direction.x, direction.y, direction.z, 1.0F, 0.0F);
        serverLevel.addFreshEntity(charge);
    }

    private void shootWindCharge(LivingEntity target) {
        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 direction = new Vec3(
                target.getX() - zombie.getX(),
                target.getEyeY() - zombie.getEyeY(),
                target.getZ() - zombie.getZ()
        ).normalize();

        WindCharge charge = new WindCharge(
                serverLevel,
                zombie.getX(),
                zombie.getEyeY(),
                zombie.getZ(),
                direction
        );
        charge.setOwner(zombie);
        charge.shoot(direction.x, direction.y, direction.z, 1.0F, 0.0F);
        serverLevel.addFreshEntity(charge);
    }

    private void steerTowardsTarget(LivingEntity target) {
        Vec3 pos = zombie.position();
        Vec3 targetPos = target.position();
        Vec3 velocity = target.getDeltaMovement();

        double dx = targetPos.x - pos.x;
        double dz = targetPos.z - pos.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 0.3D) {
            return;
        }

        double leadTicks = Math.max(2.0D, Math.min(10.0D, distance * 0.15D));
        double aimX = targetPos.x + velocity.x * leadTicks - pos.x;
        double aimZ = targetPos.z + velocity.z * leadTicks - pos.z;
        double aimDistance = Math.sqrt(aimX * aimX + aimZ * aimZ);
        if (aimDistance < 0.3D) {
            return;
        }

        double desiredSpeed = Math.max(0.0D, Math.min(JUMP_SPEED, aimDistance * 0.08D));
        double desiredX = aimX / aimDistance * desiredSpeed;
        double desiredZ = aimZ / aimDistance * desiredSpeed;

        Vec3 current = zombie.getDeltaMovement();
        zombie.setDeltaMovement(
                Mth.lerp(0.2D, current.x, desiredX),
                current.y,
                Mth.lerp(0.2D, current.z, desiredZ)
        );
    }

    private void jumpTowardsTarget(
            LivingEntity target) {

        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();

        double distance = Math.sqrt(dx * dx + dz * dz);

        if (distance < 0.01D) {
            zombie.setDeltaMovement(
                    0.0D,
                    JUMP_POWER,
                    0.0D
            );
            return;
        }

        zombie.setDeltaMovement(
                (dx / distance) * JUMP_SPEED,
                JUMP_POWER,
                (dz / distance) * JUMP_SPEED
        );
    }

    private void performMaceAttack(LivingEntity target, boolean triggerWindBurst) {

        if (zombie.distanceToSqr(target) > ATTACK_DISTANCE_SQR) {
            return;
        }

        if (!zombie.getSensing().hasLineOfSight(target)) {
            return;
        }

        zombie.getLookControl().setLookAt(target, 30.0F, 30.0F);

        double baseDamage =
                Math.max(
                        6.0D,
                        zombie.getAttributeValue(Attributes.ATTACK_DAMAGE)
                );

        double fallDistance =
                Math.max(
                        0.0D,
                        Math.min(
                                ZombieWeaponryConfig.MACE_MAX_FALL_BLOCKS,
                                (double) zombie.fallDistance
                        )
                );

        double fallBonus =
                fallDistance
                        * ZombieWeaponryConfig.MACE_FALL_DAMAGE_BONUS_PER_BLOCK;

        float damage =
                (float) Math.max(
                        1.0D,
                        baseDamage * ZombieWeaponryConfig.MACE_DAMAGE_MULTIPLIER
                                + fallBonus
                );

        boolean hit =
                target.hurtServer(
                        (ServerLevel) target.level(),
                        zombie.damageSources().mobAttack(zombie),
                        damage
                );

        if (!hit) {
            return;
        }

        zombie.swing(
                InteractionHand.MAIN_HAND,
                SwingAnimation.DEFAULT,
                false
        );

        spawnImpactParticles(target);

        if (triggerWindBurst
                && zombie.fallDistance >= 1.5F
                && isWindBurstMace()
                && zombie.level() instanceof ServerLevel sl) {
            windBurstLaunched = true;
            secondHitDone = false;
            net.minecraft.world.item.enchantment.EnchantmentHelper
                    .doPostAttackEffectsWithItemSource(
                            sl,
                            zombie,
                            zombie.damageSources().mobAttack(zombie),
                            zombie.getMainHandItem()
                    );
        }

        Vec3 knockback =
                target.position().subtract(zombie.position());

        if (knockback.lengthSqr() < 1.0E-4D) {
            knockback = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            knockback = knockback.normalize();
        }

        target.knockback(
                knockback.x,
                knockback.y,
                knockback.z,
                zombie.damageSources().mobAttack(zombie),
                1.0F
        );
    }

    private void spawnChargeParticles() {

        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        serverLevel.sendParticles(
                ParticleTypes.CRIT,
                zombie.getX(),
                zombie.getY() + 1.0D,
                zombie.getZ(),
                8,
                0.3D,
                0.5D,
                0.3D,
                0.15D
        );
    }

    private void spawnImpactParticles(LivingEntity target) {

        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        serverLevel.sendParticles(
                ParticleTypes.EXPLOSION,
                target.getX(),
                target.getY() + target.getBbHeight() * 0.5D,
                target.getZ(),
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );
    }

    private boolean isWindBurstMace() {
        for (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> holder
                : zombie.getMainHandItem().getEnchantments().keySet()) {
            if (holder.is(net.minecraft.world.item.enchantment.Enchantments.WIND_BURST)) {
                return true;
            }
        }
        return false;
    }

    private boolean isHoldingMace() {
        return MACES.contains(zombie.getMainHandItem().getItem());
    }
}
