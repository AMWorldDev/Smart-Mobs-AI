package com.smartanimals.client.mixin;

import com.smartanimals.client.render.PiglinBarterAnimationRenderState;
import com.smartanimals.client.render.ItemModelResolverAccess;
import com.smartanimals.client.render.LivingEntityRendererLayerAccess;
import com.smartanimals.client.render.PiglinBarterTabletLayer;
import com.smartanimals.entity.PiglinBarterAnimationState;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PiglinRenderer.class)
public abstract class PiglinBarterRendererMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void smartAnimals$addBarterTabletLayer(
            EntityRendererProvider.Context context,
            ModelLayerLocation piglinLayer,
            ModelLayerLocation babyPiglinLayer,
            ArmorModelSet<ModelLayerLocation> armor,
            ArmorModelSet<ModelLayerLocation> babyArmor,
            CallbackInfo ci
    ) {
        ((LivingEntityRendererLayerAccess) (Object) this)
                .smartAnimals$addLayer(new PiglinBarterTabletLayer((PiglinRenderer) (Object) this));
    }

    @Inject(
            method = "extractRenderState("
                    + "Lnet/minecraft/world/entity/monster/piglin/AbstractPiglin;"
                    + "Lnet/minecraft/client/renderer/entity/state/PiglinRenderState;F)V",
            at = @At("TAIL")
    )
    private void smartAnimals$extractBarterState(
            AbstractPiglin entity,
            PiglinRenderState state,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Piglin piglin)) {
            return;
        }

        PiglinBarterAnimationRenderState animation = (PiglinBarterAnimationRenderState) state;
        animation.smartAnimals$setPiglinUuid(piglin.getUUID());
        int phase = PiglinBarterAnimationState.phase(piglin);
        animation.smartAnimals$setBarterPhase(phase);
        animation.smartAnimals$setBarterAge(PiglinBarterAnimationState.age(piglin) + partialTick);
        animation.smartAnimals$setBought(PiglinBarterAnimationState.bought(piglin));

        ItemModelResolver resolver =
                ((ItemModelResolverAccess) (Object) this).smartAnimals$itemModelResolver();

        boolean showGold = animation.smartAnimals$hasBought()
                && phase == PiglinBarterAnimationState.BUYING;
        if (!showGold) {
            return;
        }

        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        if (state.mainArm == HumanoidArm.RIGHT) {
            state.rightHandItemStack = gold;
            resolver.updateForLiving(
                    state.rightHandItemState,
                    gold,
                    ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    piglin
            );
        } else {
            state.leftHandItemStack = gold;
            resolver.updateForLiving(
                    state.leftHandItemState,
                    gold,
                    ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                    piglin
            );
        }
    }
}
