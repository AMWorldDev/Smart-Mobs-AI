package com.smartanimals.mixin;

import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class ZombieWeaponLootMixin {

    @Inject(
            method = "dropAllDeathLoot",
            at = @At("HEAD")
    )
    private void smartAnimals$dropWeaponLoot(
            ServerLevel level,
            net.minecraft.world.damagesource.DamageSource damageSource,
            CallbackInfo ci) {

        if (!((Object) this instanceof Zombie zombie)) {
            return;
        }

        if (zombie.getType() != EntityTypes.ZOMBIE) {
            return;
        }

        if (!com.smartanimals.mechanics.Mechanics.enabled(
                com.smartanimals.mechanics.Mechanic.ZOMBIE_WEAPONS)) {
            return;
        }

        boolean weaponised = false;
        boolean isMace = false;
        for (String tag : zombie.entityTags()) {
            if (tag.startsWith("smartmobs.zombie.") && !tag.equals("smartmobs.zombie.none")) {
                weaponised = true;
            }
            if (tag.equals("smartmobs.zombie.mace")) {
                isMace = true;
            }
        }
        if (!weaponised) {
            return;
        }

        if (isMace) {
            if (!zombie.getMainHandItem().isEmpty()) {
                zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            if (!zombie.getOffhandItem().isEmpty()) {
                zombie.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            return;
        }

        ItemStack mainHand = zombie.getMainHandItem();
        if (!mainHand.isEmpty()) {
            zombie.spawnAtLocation(level, mainHand.copy());
            zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }

        ItemStack offHand = zombie.getOffhandItem();
        if (!offHand.isEmpty()) {
            zombie.spawnAtLocation(level, offHand.copy());
            zombie.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }
}
