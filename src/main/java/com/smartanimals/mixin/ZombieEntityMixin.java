package com.smartanimals.mixin;

import com.smartanimals.ai.ZombieAxeJumpAttackGoal;
import com.smartanimals.ai.UndeadDoorGoal;
import com.smartanimals.ai.ZombieFollowJumpGoal;
import com.smartanimals.ai.ZombieGroupAttackGoal;
import com.smartanimals.ai.ZombieMaceAttackGoal;
import com.smartanimals.ai.ZombieShieldBlockGoal;
import com.smartanimals.ai.ZombieSwordSweepAttackGoal;
import com.smartanimals.ai.ZombieWeaponType;
import com.smartanimals.config.ZombieWeaponryConfig;
import com.smartanimals.entity.ZombieAxeJumpAttackState;
import com.smartanimals.entity.ZombieSwordSweepState;
import com.smartanimals.entity.WinterZombieCompat;

import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ServerLevelAccessor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;

@Mixin(Zombie.class)
public class ZombieEntityMixin {

    private static final String VARIANT_TAG_PREFIX = "smartmobs.zombie.";

    @Unique
    private boolean smartAnimals$weaponTagKnown = false;

    @Unique
    private boolean smartAnimals$weaponTagPresent = false;

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void smartAnimals$registerGoals(CallbackInfo ci) {

        Zombie zombie = (Zombie) (Object) this;
        GoalSelector goalSelector =
                ((GoalSelectorAccessor) (Object) this).smartAnimals$getGoalSelector();

        if (WinterZombieCompat.isWinterZombie(zombie)) {
            goalSelector.removeAllGoals(
                    goal -> goal instanceof FleeSunGoal || goal instanceof RestrictSunGoal
            );
            return;
        }

        if (zombie.getType() != EntityTypes.ZOMBIE) {
            return;
        }

        goalSelector.addGoal(2, new ZombieAxeJumpAttackGoal(zombie));
        goalSelector.addGoal(2, new ZombieSwordSweepAttackGoal(zombie));
        goalSelector.addGoal(2, new ZombieMaceAttackGoal(zombie));
        goalSelector.addGoal(2, new ZombieShieldBlockGoal(zombie));
        goalSelector.addGoal(5, new ZombieGroupAttackGoal(zombie));
        goalSelector.addGoal(3, new ZombieFollowJumpGoal(zombie));
        goalSelector.addGoal(2, new UndeadDoorGoal(zombie));
    }

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void smartAnimals$giveWeapon(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnType,
            SpawnGroupData spawnData,
            CallbackInfoReturnable<SpawnGroupData> cir) {

        Zombie zombie = (Zombie) (Object) this;

        if (zombie.getType() != EntityTypes.ZOMBIE) {
            return;
        }

        if (spawnType == EntitySpawnReason.CONVERSION
                || spawnType == EntitySpawnReason.LOAD
                || spawnType == EntitySpawnReason.DIMENSION_TRAVEL) {
            return;
        }

        if (hasVariantTag(zombie)) {
            return;
        }

        if (!zombie.getMainHandItem().isEmpty()) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.ZOMBIE_WEAPONS)) {
            return;
        }

        Difficulty currentDifficulty = difficulty.getDifficulty();

        if (currentDifficulty == Difficulty.PEACEFUL) {
            return;
        }

        float roll = level.getRandom().nextFloat();

        ZombieWeaponType type = selectZombieWeaponType(roll, currentDifficulty);

        equipZombie(zombie, type);

        if (type != ZombieWeaponType.NONE) {
            com.smartanimals.mechanics.Mechanics.witness(
                    zombie,
                    com.smartanimals.mechanics.Mechanic.ZOMBIE_WEAPONS
            );
        }

        if (type == ZombieWeaponType.MACE
                && level.getRandom().nextFloat() < 0.03F) {
            float r = level.getRandom().nextFloat();
            int lvl = r < 0.60F ? 1 : (r < 0.90F ? 2 : 3);
            var regOpt = level.registryAccess()
                    .lookup(
                            net.minecraft.core.registries.Registries.ENCHANTMENT
                    );
            if (regOpt.isEmpty()) return;
            var reg = regOpt.get();
            var holder = reg.get(
                    net.minecraft.world.item.enchantment.Enchantments.WIND_BURST
            );
            if (holder.isPresent()) {
                ItemStack mace = zombie.getMainHandItem();
                mace.enchant(holder.get(), lvl);
                zombie.setItemSlot(EquipmentSlot.MAINHAND, mace);
            }
        }

        zombie.addTag(VARIANT_TAG_PREFIX + type.name().toLowerCase(Locale.ROOT));
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void smartAnimals$reconcileWeapons(CallbackInfo ci) {
        if (com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.ZOMBIE_WEAPONS)) {
            return;
        }

        Zombie zombie = (Zombie) (Object) this;

        if (zombie.level().isClientSide()
                || zombie.getType() != EntityTypes.ZOMBIE) {
            return;
        }

        if (!smartAnimals$weaponTagKnown) {
            smartAnimals$weaponTagKnown = true;
            smartAnimals$weaponTagPresent = hasVariantTag(zombie);
        }
        if (!smartAnimals$weaponTagPresent) {
            return;
        }
        smartAnimals$weaponTagPresent = false;

        String variantTag = null;
        for (String tag : zombie.entityTags()) {
            if (tag.startsWith(VARIANT_TAG_PREFIX)) {
                variantTag = tag;
                break;
            }
        }
        if (variantTag == null) {
            return;
        }
        zombie.removeTag(variantTag);

        switch (variantTag.substring(VARIANT_TAG_PREFIX.length())) {
            case "sword":
                smartAnimals$clearGranted(zombie, EquipmentSlot.MAINHAND, Items.IRON_SWORD);
                break;
            case "sword_and_shield":
                smartAnimals$clearGranted(zombie, EquipmentSlot.MAINHAND, Items.IRON_SWORD);
                smartAnimals$clearGranted(zombie, EquipmentSlot.OFFHAND, Items.SHIELD);
                break;
            case "shield":
                smartAnimals$clearGranted(zombie, EquipmentSlot.OFFHAND, Items.SHIELD);
                break;
            case "axe":
                smartAnimals$clearGranted(zombie, EquipmentSlot.MAINHAND, Items.IRON_AXE);
                break;
            case "mace":
                smartAnimals$clearGranted(zombie, EquipmentSlot.MAINHAND, Items.MACE);
                smartAnimals$clearGranted(zombie, EquipmentSlot.OFFHAND, Items.WIND_CHARGE);
                break;
            default:
                break;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void smartAnimals$maceResistance(CallbackInfo ci) {
        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.ZOMBIE_MACE)) {
            return;
        }

        Zombie zombie = (Zombie) (Object) this;

        if (zombie.level().isClientSide()
                || zombie.getType() != EntityTypes.ZOMBIE
                || zombie.getMainHandItem().getItem() != Items.MACE) {
            return;
        }

        ItemStack mace = zombie.getMainHandItem();
        if (!mace.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)) {
            mace.set(
                    net.minecraft.core.component.DataComponents.UNBREAKABLE,
                    net.minecraft.util.Unit.INSTANCE
            );
            zombie.setItemSlot(EquipmentSlot.MAINHAND, mace);
        }

        if (zombie.hasEffect(MobEffects.RESISTANCE)) {
            return;
        }

        zombie.addEffect(new MobEffectInstance(
                MobEffects.RESISTANCE,
                1_000_000_000,
                3,
                false,
                false,
                true
        ));
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void smartAnimals$tickAxeJumpAttackAnimation(CallbackInfo ci) {
        Zombie zombie = (Zombie) (Object) this;
        if (!zombie.level().isClientSide()
                && zombie.getType() == EntityTypes.ZOMBIE) {
            ZombieAxeJumpAttackState.tick(zombie);
            ZombieSwordSweepState.tick(zombie);
        }
    }

    @Unique
    private static void smartAnimals$clearGranted(Zombie zombie, EquipmentSlot slot, Item item) {
        if (zombie.getItemBySlot(slot).getItem() == item) {
            zombie.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static boolean hasVariantTag(Zombie zombie) {
        for (String tag : zombie.entityTags()) {
            if (tag.startsWith(VARIANT_TAG_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    private static ZombieWeaponType selectZombieWeaponType(float roll, Difficulty difficulty) {
        float cumulative = 0.0F;

        cumulative += ZombieWeaponryConfig.SWORD_CHANCE;
        if (roll < cumulative) return ZombieWeaponType.SWORD;

        cumulative += ZombieWeaponryConfig.SWORD_AND_SHIELD_CHANCE;
        if (roll < cumulative) return ZombieWeaponType.SWORD_AND_SHIELD;

        cumulative += ZombieWeaponryConfig.SHIELD_ONLY_CHANCE;
        if (roll < cumulative) return ZombieWeaponType.SHIELD;

        cumulative += ZombieWeaponryConfig.getAxeChance(difficulty);
        if (roll < cumulative) return ZombieWeaponType.AXE;

        cumulative += ZombieWeaponryConfig.getMaceChance(difficulty);
        if (roll < cumulative) return ZombieWeaponType.MACE;

        return ZombieWeaponType.NONE;
    }

    private static void equipZombie(Zombie zombie, ZombieWeaponType type) {
        RandomSource random = zombie.getRandom();
        switch (type) {
            case SWORD:
                zombie.setItemSlot(EquipmentSlot.MAINHAND, worn(new ItemStack(Items.IRON_SWORD), random));
                break;
            case SWORD_AND_SHIELD:
                zombie.setItemSlot(EquipmentSlot.MAINHAND, worn(new ItemStack(Items.IRON_SWORD), random));
                zombie.setItemSlot(EquipmentSlot.OFFHAND, worn(new ItemStack(Items.SHIELD), random));
                break;
            case SHIELD:
                zombie.setItemSlot(EquipmentSlot.OFFHAND, worn(new ItemStack(Items.SHIELD), random));
                break;
            case AXE:
                zombie.setItemSlot(EquipmentSlot.MAINHAND, worn(new ItemStack(Items.IRON_AXE), random));
                break;
            case MACE:
                ItemStack mace = worn(new ItemStack(Items.MACE), random);

                mace.set(
                        net.minecraft.core.component.DataComponents.UNBREAKABLE,
                        net.minecraft.util.Unit.INSTANCE
                );
                zombie.setItemSlot(EquipmentSlot.MAINHAND, mace);
                zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.WIND_CHARGE));
                break;
            case NONE:
            default:
                break;
        }
    }

    private static ItemStack worn(ItemStack stack, RandomSource random) {
        int max = stack.getMaxDamage();
        if (max <= 1) {
            return stack;
        }
        float fraction = 0.15F + random.nextFloat() * 0.55F;
        int damage = (int) (max * fraction);
        if (damage < 1) damage = 1;
        if (damage >= max) damage = max - 1;
        stack.setDamageValue(damage);
        return stack;
    }
}
