package com.smartanimals.mechanics;

import com.smartanimals.entity.SlimeStickyState;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.phys.AABB;

public final class SlimeStickySystem {

    private static final int ROLL_INTERVAL_TICKS = 400;
    private static final float ROLL_CHANCE = 0.10F;
    private static final int COOLDOWN_TICKS = 300;

    private static final int TRAP_MIN_TICKS = 140;
    private static final int TRAP_SPAN_TICKS = 121;

    private static final int ENTER_TICKS = 18;
    private static final int MELT_TICKS = 96;
    private static final int EXIT_TICKS = 40;

    private static final int SLOW_DURATION = 10;
    private static final int OOZING_DURATION = 100;
    private static final double CATCH_INFLATE_XZ = 0.4D;
    private static final double CATCH_INFLATE_Y = 0.8D;

    private static final Identifier ROOT_SPEED_ID =
            Identifier.fromNamespaceAndPath("smartanimals", "slime_sticky_root_speed");
    private static final Identifier ROOT_JUMP_ID =
            Identifier.fromNamespaceAndPath("smartanimals", "slime_sticky_root_jump");
    private static final AttributeModifier.Operation MULTIPLY_ZERO =
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

    private SlimeStickySystem() {
    }

    public static void tick(Slime slime) {
        if (slime.level().isClientSide() || !(slime.level() instanceof ServerLevel level)) {
            return;
        }

        if (slime.isNoAi()) {
            slime.setNoAi(false);
        }
        if (slime.isNoGravity()) {
            slime.setNoGravity(false);
        }
        int phase = SlimeStickyState.phase(slime);
        int age = SlimeStickyState.age(slime);
        switch (phase) {
            case SlimeStickyState.NONE -> tickIdle(slime, level);
            case SlimeStickyState.ENTER -> {
                if (meltTrigger(slime, level)) {
                    SlimeStickyState.set(slime, SlimeStickyState.MELT, 0);
                } else if (age + 1 >= ENTER_TICKS) {
                    SlimeStickyState.set(slime, SlimeStickyState.IDLE, 0);
                } else {
                    SlimeStickyState.set(slime, SlimeStickyState.ENTER, age + 1);
                }
            }
            case SlimeStickyState.IDLE -> {
                if (meltTrigger(slime, level)) {
                    SlimeStickyState.set(slime, SlimeStickyState.MELT, 0);
                } else if (age + ENTER_TICKS >= SlimeStickyState.trapTicks(slime)) {
                    SlimeStickyState.set(slime, SlimeStickyState.EXIT, 0);
                } else {
                    SlimeStickyState.set(slime, SlimeStickyState.IDLE, age + 1);
                }
            }
            case SlimeStickyState.MELT -> {
                if (age + 1 >= MELT_TICKS) {
                    finish(slime);
                } else {
                    SlimeStickyState.set(slime, SlimeStickyState.MELT, age + 1);
                }
            }
            case SlimeStickyState.EXIT -> {
                if (age + 1 >= EXIT_TICKS) {
                    finish(slime);
                } else {
                    SlimeStickyState.set(slime, SlimeStickyState.EXIT, age + 1);
                }
            }
            default -> {
            }
        }
        int nowPhase = SlimeStickyState.phase(slime);

        if (SlimeStickyState.isTrapActive(nowPhase)) {
            root(slime);
        } else {
            unroot(slime);
        }

        if (SlimeStickyState.isTrapActive(nowPhase)
                && slime.tickCount % 5 == 0) {
            applyContact(slime, level);
        }
    }

    private static void tickIdle(Slime slime, ServerLevel level) {
        SlimeStickyState.tickCooldown(slime);
        if (SlimeStickyState.cooldown(slime) > 0 || !Mechanics.enabled(Mechanic.SLIME_STICKY)) {
            return;
        }

        if (Math.floorMod(slime.tickCount + slime.getId(), ROLL_INTERVAL_TICKS) != 0
                || slime.getRandom().nextFloat() >= ROLL_CHANCE) {
            return;
        }
        SlimeStickyState.set(slime, SlimeStickyState.ENTER, 0);
        SlimeStickyState.setTrapTicks(slime,
                TRAP_MIN_TICKS + slime.getRandom().nextInt(TRAP_SPAN_TICKS));
        slime.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        slime.getNavigation().stop();
        Mechanics.witness(slime, Mechanic.SLIME_STICKY);
    }

    private static void finish(Slime slime) {
        SlimeStickyState.set(slime, SlimeStickyState.NONE, 0);
        SlimeStickyState.setCooldown(slime, COOLDOWN_TICKS);
        slime.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        slime.getNavigation().stop();
        slime.setJumping(false);
    }

    private static void root(Slime slime) {
        apply(slime, Attributes.MOVEMENT_SPEED, ROOT_SPEED_ID);
        apply(slime, Attributes.JUMP_STRENGTH, ROOT_JUMP_ID);
    }

    private static void unroot(Slime slime) {
        remove(slime, Attributes.MOVEMENT_SPEED, ROOT_SPEED_ID);
        remove(slime, Attributes.JUMP_STRENGTH, ROOT_JUMP_ID);
    }

    private static void apply(Slime slime,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
            Identifier id) {
        AttributeInstance inst = slime.getAttribute(attr);
        if (inst != null && !inst.hasModifier(id)) {
            inst.addTransientModifier(
                    new AttributeModifier(id, -1.0D, MULTIPLY_ZERO));
        }
    }

    private static void remove(Slime slime,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
            Identifier id) {
        AttributeInstance inst = slime.getAttribute(attr);
        if (inst != null) {
            inst.removeModifier(id);
        }
    }

    private static void applyContact(Slime slime, ServerLevel level) {
        AABB catchBox = slime.getBoundingBox()
                .inflate(CATCH_INFLATE_XZ, CATCH_INFLATE_Y, CATCH_INFLATE_XZ);
        for (LivingEntity victim : level.getEntitiesOfClass(
                LivingEntity.class, catchBox,
                e -> e != slime && e.isAlive() && !(e instanceof Slime))) {
            victim.addEffect(new MobEffectInstance(
                    MobEffects.SLOWNESS, SLOW_DURATION, 2, false, false));
            if (!victim.hasEffect(MobEffects.OOZING)) {
                victim.addEffect(new MobEffectInstance(
                        MobEffects.OOZING, OOZING_DURATION, 0, false, false));
            }

        }
    }

    private static boolean meltTrigger(Slime slime, ServerLevel level) {

        if (level.isRainingAt(slime.blockPosition())) {
            return true;
        }

        BlockPos center = slime.blockPosition();
        for (int x = center.getX() - 2; x <= center.getX() + 2; x++) {
            for (int y = center.getY() - 1; y <= center.getY() + 2; y++) {
                for (int z = center.getZ() - 2; z <= center.getZ() + 2; z++) {
                    if (level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
