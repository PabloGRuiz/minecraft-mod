package com.pablo.tenseicraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.VoidbornStalkerEntity;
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
 * Modelo 3D animado del Voidborn Stalker:
 * - Postura marcadamente encorvada hacia adelante con largos brazos ganchudos colgando.
 * - Mandíbula articulada que se desencaja y abre de par en par al gritar frente al jugador.
 * - Tics perturbadores de cabeza, respiración pesada y paso acechante inquietante.
 */
public class VoidbornStalkerModel extends EntityModel<VoidbornStalkerEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "voidborn_stalker"), "main");

    private final ModelPart root;
    private final ModelPart upper_body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart left_legs;
    private final ModelPart right_legs;
    private final ModelPart left_arms;
    private final ModelPart right_arms;

    public VoidbornStalkerModel(ModelPart root) {
        this.root = root.getChild("root");
        this.left_legs = this.root.getChild("left_legs");
        this.right_legs = this.root.getChild("right_legs");
        this.upper_body = this.root.getChild("upper_body");
        this.head = this.upper_body.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.left_arms = this.upper_body.getChild("left_arms");
        this.right_arms = this.upper_body.getChild("right_arms");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        // Raíz en la cadera/pelvis (0, 6, 2) en espacio del modelo (18px sobre el suelo = y 24)
        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 6.0F, 2.0F));

        // Piernas apoyadas en el suelo independientemente del encorvamiento del torso
        root.addOrReplaceChild("left_legs", CubeListBuilder.create()
                .texOffs(46, 29).addBox(5.0F, -2.0F, -1.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(52, 0).addBox(5.0F, 8.0F, -1.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-3.0F, 0.0F, 0.0F));

        root.addOrReplaceChild("right_legs", CubeListBuilder.create()
                .texOffs(46, 43).addBox(-9.0F, -2.0F, -1.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(12, 55).addBox(-9.0F, 8.0F, -1.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(3.0F, 0.0F, 0.0F));

        // Torso superior pivoteado en la cintura para poder encorvarse hacia adelante de forma natural
        PartDefinition upper_body = root.addOrReplaceChild("upper_body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -21.0F, -4.0F, 12.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(44, 19).addBox(-3.0F, -12.0F, -1.0F, 6.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 17).addBox(-5.0F, -6.0F, -1.0F, 10.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        // Cabeza hija del torso encorvado (preserva posición exacta: world y = -20, z = -4)
        PartDefinition head = upper_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(22, 25).addBox(-4.0F, -7.0F, -3.0F, 8.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 36).addBox(-4.0F, -7.0F, 0.0F, 8.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 25).addBox(-4.0F, -7.0F, 3.0F, 8.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 19).addBox(-4.0F, 1.0F, -3.0F, 8.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
                .texOffs(28, 55).addBox(-2.0F, 1.0F, 3.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -26.0F, -6.0F));

        // Mandíbula articulada
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(34, 62).addBox(-5.0F, -2.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(38, 62).addBox(-5.0F, -1.0F, -2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(58, 57).addBox(-5.0F, 1.0F, -5.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(58, 61).addBox(-5.0F, 0.0F, -7.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(62, 37).addBox(4.0F, -2.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(62, 42).addBox(4.0F, -1.0F, -2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(60, 14).addBox(4.0F, 1.0F, -5.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(28, 62).addBox(4.0F, 0.0F, -7.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(40, 22).addBox(-4.0F, 0.0F, -7.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(18, 52).addBox(-1.0F, 0.0F, -7.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(28, 20).addBox(-3.0F, 1.0F, -7.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(40, 22).mirror().addBox(3.0F, 0.0F, -7.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(0.0F, 2.0F, 4.0F));

        // Brazos largos pivoteados en los hombros (0, -19, -2) con dedos en garra curvados hacia adentro
        PartDefinition left_arms = upper_body.addOrReplaceChild("left_arms", CubeListBuilder.create()
                .texOffs(22, 36).addBox(6.0F, -2.0F, -1.0F, 3.0F, 16.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 36).addBox(6.0F, 14.0F, -1.0F, 3.0F, 16.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -19.0F, -2.0F));

        PartDefinition dedos = left_arms.addOrReplaceChild("dedos", CubeListBuilder.create()
                .texOffs(64, 24).addBox(8.0F, 30.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 61).addBox(8.0F, 30.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 64).addBox(8.0F, 30.0F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);
        // Puntas de los dedos curvadas hacia adentro en garra (como en la referencia)
        dedos.addOrReplaceChild("left_claws_tip", CubeListBuilder.create()
                .texOffs(0, 65).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 65).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 65).addBox(-1.0F, 0.0F, 1.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(9.0F, 32.0F, 0.0F, 0.0F, 0.0F, 0.52F));
        // Pulgar izquierdo en su brazo correcto (+6.0F) apuntando hacia adentro en garra
        dedos.addOrReplaceChild("cube_r1", CubeListBuilder.create()
                .texOffs(62, 50).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.5F, 29.0F, 0.0F, 0.0F, 0.0F, 0.45F));

        PartDefinition right_arms = upper_body.addOrReplaceChild("right_arms", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-9.0F, -2.0F, -1.0F, 3.0F, 16.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(0, 46).addBox(-9.0F, 14.0F, -1.0F, 3.0F, 16.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -19.0F, -2.0F));

        PartDefinition dedos2 = right_arms.addOrReplaceChild("dedos2", CubeListBuilder.create()
                .texOffs(62, 54).addBox(-9.0F, 30.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(46, 63).addBox(-9.0F, 30.0F, 0.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(50, 63).addBox(-9.0F, 30.0F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);
        // Puntas de los dedos curvadas hacia adentro en garra (como en la referencia)
        dedos2.addOrReplaceChild("right_claws_tip", CubeListBuilder.create()
                .texOffs(54, 63).addBox(0.0F, 0.0F, -1.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 18).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 21).addBox(0.0F, 0.0F, 1.0F, 1.0F, 2.5F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-9.0F, 32.0F, 0.0F, 0.0F, 0.0F, -0.52F));
        // Pulgar derecho en su brazo correcto (-6.5F) apuntando hacia adentro en garra
        dedos2.addOrReplaceChild("cube_r2", CubeListBuilder.create()
                .texOffs(42, 63).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.5F, 29.0F, 0.0F, 0.0F, 0.0F, -0.45F));

        // Púas dorsales hijas del torso
        PartDefinition spikes = upper_body.addOrReplaceChild("spikes", CubeListBuilder.create(), PartPose.offset(0.0F, -19.0F, 3.0F));
        spikes.addOrReplaceChild("up", CubeListBuilder.create()
                .texOffs(12, 46).addBox(-1.0F, -2.0F, 0.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(62, 29).addBox(-1.0F, -2.0F, 3.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(28, 22).addBox(-1.0F, -2.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(12, 46).mirror().addBox(0.0F, -2.0F, 0.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(62, 29).mirror().addBox(0.0F, -2.0F, 3.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(28, 22).mirror().addBox(0.0F, -2.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5236F, 0.0F, 0.0F));

        spikes.addOrReplaceChild("down", CubeListBuilder.create()
                .texOffs(50, 57).addBox(-1.0F, -1.0F, 0.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(62, 33).addBox(-1.0F, -1.0F, 3.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(12, 52).addBox(-1.0F, -1.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(50, 57).mirror().addBox(0.0F, -1.0F, 0.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(62, 33).mirror().addBox(0.0F, -1.0F, 3.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(12, 52).mirror().addBox(0.0F, -1.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, -0.3491F, 0.0F, 0.0F));

        spikes.addOrReplaceChild("middle", CubeListBuilder.create()
                .texOffs(42, 57).addBox(-1.0F, -4.0F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(52, 14).addBox(-1.0F, -4.0F, 2.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
                .texOffs(34, 22).addBox(-1.0F, -4.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(42, 57).mirror().addBox(0.0F, -4.0F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(52, 14).mirror().addBox(0.0F, -4.0F, 2.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(34, 22).mirror().addBox(0.0F, -4.0F, 5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false),
                PartPose.offset(0.0F, 5.0F, 2.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(VoidbornStalkerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float speed = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        int screamTicks = entity.getScreamTicks();
        boolean screaming = screamTicks > 0;

        // Postura SIEMPRE encorvada hacia adelante (+xRot) con respiración tensa y lenta
        float breath = Mth.sin(ageInTicks * 0.09F) * 0.04F;
        float hunch = screaming ? 0.16F : (0.30F + speed * 0.10F + breath);
        this.upper_body.xRot = hunch;
        this.upper_body.zRot = Mth.sin(limbSwing * 0.65F) * 0.06F * speed;

        // Cabeza contrapesando el encorvamiento para clavar la mirada + tics perturbadores
        float creepyTwitch = (Mth.sin(ageInTicks * 0.37F) > 0.94F) ? Mth.sin(ageInTicks * 3.1F) * 0.22F : 0.0F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.8F;
        this.head.xRot = -hunch * 0.65F + headPitch * ((float) Math.PI / 180.0F) * 0.6F - (screaming ? 0.18F : 0.0F);
        this.head.zRot = 0.08F * Mth.sin(ageInTicks * 0.07F) + creepyTwitch;

        // Mandíbula: tiembla en silencio y se desencaja brutalmente abierta al gritar
        if (screaming) {
            float open = 0.72F + Mth.sin(ageInTicks * 1.9F) * 0.12F;
            this.jaw.xRot = open;
        } else {
            this.jaw.xRot = 0.06F + Math.max(0.0F, Mth.sin(ageInTicks * 0.16F)) * 0.10F;
        }

        // Piernas largas con paso acechante
        float legSwing = Mth.cos(limbSwing * 0.65F) * 0.55F * speed;
        this.right_legs.xRot = legSwing;
        this.left_legs.xRot = -legSwing;

        // Brazos larguísimos colgando hacia abajo desde los hombros encorvados (o alzados al gritar)
        if (screaming) {
            float shake = Mth.sin(ageInTicks * 2.2F) * 0.14F;
            this.right_arms.xRot = -1.25F + shake;
            this.left_arms.xRot = -1.25F - shake;
            this.right_arms.zRot = 0.22F;
            this.left_arms.zRot = -0.22F;
        } else {
            float armSwing = Mth.cos(limbSwing * 0.65F) * 0.42F * speed;
            this.right_arms.xRot = -hunch * 0.85F - armSwing - 0.12F;
            this.left_arms.xRot = -hunch * 0.85F + armSwing - 0.12F;
            this.right_arms.zRot = 0.06F + Mth.sin(ageInTicks * 0.08F) * 0.04F;
            this.left_arms.zRot = -0.06F - Mth.sin(ageInTicks * 0.08F) * 0.04F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
