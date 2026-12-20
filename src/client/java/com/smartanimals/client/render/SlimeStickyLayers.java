package com.smartanimals.client.render;

import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;

public final class SlimeStickyLayers {

    private SlimeStickyLayers() {
    }

    public static LayerDefinition inner() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(64, 16)
                        .addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F),
                PartPose.offset(0.0F, 23.0F, 0.0F));

        root.addOrReplaceChild("eyes", CubeListBuilder.create()
                        .texOffs(96, 0)
                        .addBox(-3.25F, -1.0F, -3.25F, 2.0F, 2.0F, 2.0F)
                        .texOffs(96, 4)
                        .addBox(1.25F, -1.0F, -3.25F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));

        root.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(96, 8)
                        .addBox(0.0F, -0.5F, -3.25F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 21.5F, 0.0F));

        return LayerDefinition.create(mesh, 128, 32);
    }

    public static LayerDefinition outer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 32);
    }
}
