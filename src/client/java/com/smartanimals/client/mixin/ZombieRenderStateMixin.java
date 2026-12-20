package com.smartanimals.client.mixin;

import com.smartanimals.client.render.ZombieAxeAttackRenderState;
import com.smartanimals.client.render.ZombieSwordSweepRenderState;
import com.smartanimals.entity.ZombieAxeJumpAttackState;
import com.smartanimals.entity.ZombieSwordSweepState;

import net.minecraft.client.renderer.entity.state.ZombieRenderState;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(ZombieRenderState.class)
public class ZombieRenderStateMixin implements ZombieAxeAttackRenderState, ZombieSwordSweepRenderState {

    private float smartAnimals$axeAttackAgeTicks = -1.0F;
    private int smartAnimals$axeAttackVariant = ZombieAxeJumpAttackState.VARIANT_NONE;
    private float smartAnimals$swordSweepAgeTicks = -1.0F;
    private int smartAnimals$swordSweepVariant = ZombieSwordSweepState.VARIANT_NONE;

    @Override
    public float smartAnimals$axeAttackAgeTicks() {
        return this.smartAnimals$axeAttackAgeTicks;
    }

    @Override
    public void smartAnimals$setAxeAttackAgeTicks(float age) {
        this.smartAnimals$axeAttackAgeTicks = age;
    }

    @Override
    public int smartAnimals$axeAttackVariant() {
        return this.smartAnimals$axeAttackVariant;
    }

    @Override
    public void smartAnimals$setAxeAttackVariant(int variant) {
        this.smartAnimals$axeAttackVariant = variant;
    }

    @Override
    public float smartAnimals$swordSweepAgeTicks() {
        return this.smartAnimals$swordSweepAgeTicks;
    }

    @Override
    public void smartAnimals$setSwordSweepAgeTicks(float age) {
        this.smartAnimals$swordSweepAgeTicks = age;
    }

    @Override
    public int smartAnimals$swordSweepVariant() {
        return this.smartAnimals$swordSweepVariant;
    }

    @Override
    public void smartAnimals$setSwordSweepVariant(int variant) {
        this.smartAnimals$swordSweepVariant = variant;
    }

}
