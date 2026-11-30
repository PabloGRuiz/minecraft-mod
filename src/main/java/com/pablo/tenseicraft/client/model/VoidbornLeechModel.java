package com.pablo.tenseicraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.VoidbornLeechEntity;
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
 * Modelo 3D animado del Voidborn Leech (8 patas insectoides + fauces articuladas):
 * - Marcha alternada realista de 8 patas al arrastrarse.
 * - Fauces (mandíbulas) que tiemblan suavemente y se cierran de golpe al morder.
 * - Respiración/pulsación sutil del caparazón del Vacío.
 */
public class VoidbornLeechModel extends EntityModel<VoidbornLeechEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "voidborn_leech"), "main");

    private final ModelPart body;
    private final ModelPart face;
    private final ModelPart left_mandible;
    private final ModelPart right_mandible;
    private final ModelPart right_legs;
    private final ModelPart behind_leg;
    private final ModelPart front_leg;
    private final ModelPart middlane_front_leg;
    private final ModelPart middlane_behind_leg;
    private final ModelPart left_legs;
    private final ModelPart front;
    private final ModelPart middlane_front;
    private final ModelPart middlane_behind;
    private final ModelPart behind;

    public VoidbornLeechModel(ModelPart root) {
        this.body = root.getChild("body");
        this.face = this.body.getChild("face");
        ModelPart fauces = this.face.getChild("fauces");
        this.right_mandible = fauces.getChild("right_mandible");
        this.left_mandible = fauces.getChild("left_mandible");

        this.right_legs = root.getChild("right_legs");
        this.behind_leg = this.right_legs.getChild("behind_leg");
        this.front_leg = this.right_legs.getChild("front_leg");
        this.middlane_front_leg = this.right_legs.getChild("middlane_front_leg");
        this.middlane_behind_leg = this.right_legs.getChild("middlane_behind_leg");

        this.left_legs = root.getChild("left_legs");
        this.front = this.left_legs.getChild("front");
        this.middlane_front = this.left_legs.getChild("middlane_front");
        this.middlane_behind = this.left_legs.getChild("middlane_behind");
        this.behind = this.left_legs.getChild("behind");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 19).addBox(5.0F, -3.0F, -6.0F, 1.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 36).addBox(6.0F, -3.0F, -5.0F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(22, 36).addBox(-7.0F, -3.0F, -5.0F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(48, 4).addBox(-3.0F, -3.0F, 7.0F, 6.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(44, 36).addBox(7.0F, -3.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(44, 47).addBox(-8.0F, -3.0F, -3.0F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(26, 19).addBox(-6.0F, -3.0F, -6.0F, 1.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
                .texOffs(0, 0).addBox(-5.0F, -3.0F, -7.0F, 10.0F, 5.0F, 14.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        PartDefinition face = body.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.0F, -2.0F, -2.0F, 8.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, -6.0F));

        // Fauces divididas en mandíbula izquierda y derecha pivoteadas en su raíz para abrir/cerrar al morder
        PartDefinition fauces = face.addOrReplaceChild("fauces", CubeListBuilder.create(), PartPose.ZERO);
        fauces.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(48, 14).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-3.0F, 0.0F, -2.0F));
        fauces.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(48, 10).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(3.0F, 0.0F, -2.0F));

        body.addOrReplaceChild("details", CubeListBuilder.create()
                .texOffs(22, 51).addBox(1.0F, -3.0F, -1.0F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 53).addBox(-1.0F, -2.0F, -3.0F, 0.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 51).addBox(6.0F, -3.0F, -2.0F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 12).addBox(5.0F, -1.0F, -3.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 51).addBox(5.0F, 0.0F, -5.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 10).addBox(0.0F, -1.0F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 30).addBox(0.0F, 0.0F, -4.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(40, 57).addBox(-2.0F, -1.0F, -4.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 51).addBox(-2.0F, 0.0F, -6.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.0F, -4.0F, 7.0F));

        PartDefinition right_legs = partdefinition.addOrReplaceChild("right_legs", CubeListBuilder.create(), PartPose.offset(-4.0F, 24.0F, 0.0F));

        PartDefinition behind_leg = right_legs.addOrReplaceChild("behind_leg", CubeListBuilder.create(), PartPose.offset(-2.0F, -3.0F, 5.0F));
        behind_leg.addOrReplaceChild("cube_r1", CubeListBuilder.create()
                .texOffs(6, 57).addBox(-4.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 53).addBox(-4.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(36, 51).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.6109F, 0.0F));

        PartDefinition front_leg = right_legs.addOrReplaceChild("front_leg", CubeListBuilder.create(), PartPose.offset(-2.0F, -3.0F, -3.0F));
        front_leg.addOrReplaceChild("cube_r2", CubeListBuilder.create()
                .texOffs(14, 57).addBox(-4.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 55).addBox(-4.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 20).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.6109F, 0.0F));

        PartDefinition middlane_front_leg = right_legs.addOrReplaceChild("middlane_front_leg", CubeListBuilder.create(), PartPose.offset(-3.0F, -3.0F, -1.0F));
        middlane_front_leg.addOrReplaceChild("cube_r3", CubeListBuilder.create()
                .texOffs(22, 57).addBox(-4.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(32, 55).addBox(-4.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 24).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1745F, 0.0F));

        PartDefinition middlane_behind_leg = right_legs.addOrReplaceChild("middlane_behind_leg", CubeListBuilder.create(), PartPose.offset(-3.0F, -3.0F, 2.0F));
        middlane_behind_leg.addOrReplaceChild("cube_r4", CubeListBuilder.create()
                .texOffs(36, 57).addBox(-4.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 57).addBox(-4.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 28).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.2182F, 0.0F));

        PartDefinition left_legs = partdefinition.addOrReplaceChild("left_legs", CubeListBuilder.create(), PartPose.offset(4.0F, 24.0F, 0.0F));

        PartDefinition front = left_legs.addOrReplaceChild("front", CubeListBuilder.create(), PartPose.offset(2.0F, -3.0F, -3.0F));
        front.addOrReplaceChild("cube_r5", CubeListBuilder.create()
                .texOffs(12, 55).addBox(3.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 33).addBox(2.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 51).addBox(0.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.6109F, 0.0F));

        PartDefinition middlane_front = left_legs.addOrReplaceChild("middlane_front", CubeListBuilder.create(), PartPose.offset(3.0F, -3.0F, -1.0F));
        middlane_front.addOrReplaceChild("cube_r6", CubeListBuilder.create()
                .texOffs(10, 57).addBox(3.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 53).addBox(2.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 18).addBox(0.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1745F, 0.0F));

        PartDefinition middlane_behind = left_legs.addOrReplaceChild("middlane_behind", CubeListBuilder.create(), PartPose.offset(3.0F, -3.0F, 2.0F));
        middlane_behind.addOrReplaceChild("cube_r7", CubeListBuilder.create()
                .texOffs(18, 57).addBox(3.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(6, 55).addBox(2.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 22).addBox(0.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.2182F, 0.0F));

        PartDefinition behind = left_legs.addOrReplaceChild("behind", CubeListBuilder.create(), PartPose.offset(2.0F, -3.0F, 5.0F));
        behind.addOrReplaceChild("cube_r8", CubeListBuilder.create()
                .texOffs(32, 57).addBox(3.0F, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 55).addBox(2.0F, 1.0F, 0.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(52, 26).addBox(0.0F, 0.0F, 0.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.6109F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(VoidbornLeechEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float speed = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        int biteTicks = entity.getBiteTicks();

        // Respiración orgánica del caparazón + ligero vaivén al arrastrarse
        float breath = Mth.sin(ageInTicks * 0.14F) * 0.35F;
        float crawlSway = Mth.sin(limbSwing * 1.4F) * 0.07F * speed;
        this.body.y = 22.0F + breath;
        this.body.zRot = crawlSway;
        this.body.xRot = (biteTicks > 0) ? -0.14F * Mth.sin((biteTicks / 10.0F) * (float) Math.PI) : 0.0F;

        // Fauces: temblor sutil en reposo, mordida seca al atacar
        float idleChatter = Mth.sin(ageInTicks * 0.25F) * 0.10F;
        float biteSnap = (biteTicks > 0) ? Mth.sin((biteTicks / 10.0F) * (float) Math.PI) * 0.55F : 0.0F;
        this.right_mandible.yRot = -0.12F + idleChatter + biteSnap;
        this.left_mandible.yRot = 0.12F - idleChatter - biteSnap;

        // Marcha alternada de 8 patas (patrón insectoide realista)
        float swingA = Mth.cos(limbSwing * 1.6F) * 0.48F * speed;
        float swingB = -swingA;
        float liftA = Math.max(0.0F, Mth.sin(limbSwing * 1.6F)) * 0.32F * speed;
        float liftB = Math.max(0.0F, -Mth.sin(limbSwing * 1.6F)) * 0.32F * speed;

        // Patas derechas
        this.front_leg.yRot = swingA;
        this.front_leg.zRot = liftA;
        this.middlane_front_leg.yRot = swingB;
        this.middlane_front_leg.zRot = liftB;
        this.middlane_behind_leg.yRot = swingA;
        this.middlane_behind_leg.zRot = liftA;
        this.behind_leg.yRot = swingB;
        this.behind_leg.zRot = liftB;

        // Patas izquierdas (fase opuesta para equilibrio real de 8 patas)
        this.front.yRot = swingB;
        this.front.zRot = -liftB;
        this.middlane_front.yRot = swingA;
        this.middlane_front.zRot = -liftA;
        this.middlane_behind.yRot = swingB;
        this.middlane_behind.zRot = -liftB;
        this.behind.yRot = swingA;
        this.behind.zRot = -liftA;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.right_legs.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.left_legs.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
