package com.pablo.tenseicraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.GrimoireEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Modelo 3D del Grimorio flotante estilo Black Clover (adaptado de Blockbench bc_grimoire).
 */
public class GrimoireModel extends EntityModel<GrimoireEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "bc_grimoire"), "main");

    private final ModelPart cover;
    private final ModelPart pages;
    private final ModelPart pageR3;
    private final ModelPart pageR4;
    private final ModelPart pageR5;
    private final ModelPart pageR6;
    private final ModelPart pageR7;
    private final ModelPart pageR8;

    public GrimoireModel(ModelPart root) {
        this.cover = root.getChild("cover");
        this.pages = root.getChild("pages");
        this.pageR3 = this.pages.getChild("cube_r3");
        this.pageR4 = this.pages.getChild("cube_r4");
        this.pageR5 = this.pages.getChild("cube_r5");
        this.pageR6 = this.pages.getChild("cube_r6");
        this.pageR7 = this.pages.getChild("cube_r7");
        this.pageR8 = this.pages.getChild("cube_r8");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition cover = partdefinition.addOrReplaceChild("cover",
                CubeListBuilder.create().texOffs(0, 18)
                        .addBox(0.7F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        cover.addOrReplaceChild("cube_r1",
                CubeListBuilder.create().texOffs(0, 9)
                        .addBox(-5.0F, -8.0F, 0.0F, 6.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(1.0F, 0.0F, -0.7F, 0.0F, -0.7854F, 0.0F));

        cover.addOrReplaceChild("cube_r2",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-5.0F, -8.0F, 0.0F, 6.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.3F, 0.0F, 0.7854F, 0.0F));

        PartDefinition pages = partdefinition.addOrReplaceChild("pages",
                CubeListBuilder.create().texOffs(14, 0)
                        .addBox(-4.0F, -8.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        pages.addOrReplaceChild("cube_r3",
                CubeListBuilder.create().texOffs(14, 16)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, 0.1745F, 0.0F));

        pages.addOrReplaceChild("cube_r4",
                CubeListBuilder.create().texOffs(14, 16)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, 0.3491F, 0.0F));

        pages.addOrReplaceChild("cube_r5",
                CubeListBuilder.create().texOffs(14, 8)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, -0.6109F, 0.0F));

        pages.addOrReplaceChild("cube_r6",
                CubeListBuilder.create().texOffs(14, 8)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, -0.4363F, 0.0F));

        pages.addOrReplaceChild("cube_r7",
                CubeListBuilder.create().texOffs(14, 8)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, -0.1745F, 0.0F));

        pages.addOrReplaceChild("cube_r8",
                CubeListBuilder.create().texOffs(14, 8)
                        .addBox(-4.5F, -4.0F, 0.0F, 5.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.5F, -4.0F, 0.0F, 0.0F, 0.5672F, 0.0F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void setupAnim(GrimoireEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // Leve aleteo de hojas pasando suavemente mientras el grimorio flota abierto
        float wave = Mth.sin(ageInTicks * 0.14F);
        this.pageR3.yRot = 0.1745F + wave * 0.09F;
        this.pageR4.yRot = 0.3491F + Mth.cos(ageInTicks * 0.17F) * 0.08F;
        this.pageR5.yRot = -0.6109F - wave * 0.07F;
        this.pageR6.yRot = -0.4363F + Mth.sin(ageInTicks * 0.11F) * 0.08F;
        this.pageR7.yRot = -0.1745F - Mth.cos(ageInTicks * 0.15F) * 0.10F;
        this.pageR8.yRot = 0.5672F + Mth.sin(ageInTicks * 0.13F) * 0.06F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        cover.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        pages.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
