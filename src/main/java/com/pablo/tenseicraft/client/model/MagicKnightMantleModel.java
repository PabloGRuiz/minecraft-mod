package com.pablo.tenseicraft.client.model;

import com.pablo.tenseicraft.TenseiCraftMod;
import net.minecraft.client.model.HumanoidModel;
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
import net.minecraft.world.entity.LivingEntity;

/**
 * Modelo 3D del Manto de Caballero Mágico (estilo Toros Negros):
 * - Cuello alto y capucha recogida en la espalda
 * - Solapas frontales abiertas con broche dorado
 * - Hombros drapeados con borde dorado
 * - Capa trasera corta dinámica con el emblema dorado
 */
public class MagicKnightMantleModel extends HumanoidModel<LivingEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "magic_knight_mantle"), "main");

    private final ModelPart backCape;

    public MagicKnightMantleModel(ModelPart root) {
        super(root);
        this.backCape = this.body.getChild("back_cape");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Limpiar geometría humanoid base para dejar únicamente el manto
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        // Canesú superior sobre hombros y pecho
                        .texOffs(0, 26).addBox(-4.0F, -0.1F, -2.5F, 8.0F, 4.0F, 5.0F, new CubeDeformation(0.28F))
                        // Solapas frontales abiertas (estilo chaleco/manto corto)
                        .texOffs(28, 0).addBox(1.5F, 0.0F, -2.55F, 3.0F, 7.0F, 1.0F, new CubeDeformation(0.05F))
                        .texOffs(28, 0).mirror().addBox(-4.5F, 0.0F, -2.55F, 3.0F, 7.0F, 1.0F, new CubeDeformation(0.05F))
                        // Broche dorado central con lazo carmesí
                        .texOffs(38, 14).addBox(-2.0F, 0.4F, -2.85F, 4.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                        // Cuello alto trasero y laterales
                        .texOffs(38, 0).addBox(-5.0F, -3.5F, 1.9F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 14).addBox(4.0F, -3.5F, -2.4F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 14).mirror().addBox(-5.0F, -3.5F, -2.4F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
                        // Capucha recogida detrás del cuello
                        .texOffs(14, 14).addBox(-4.0F, -0.2F, 2.0F, 8.0F, 4.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.ZERO);

        // Capa corta trasera con emblema de escuadrón y vuelo dinámico
        body.addOrReplaceChild("back_cape",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, 0.0F, -0.4F, 12.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.3F, 0.22F, 0.0F, 0.0F));

        // Hombros drapeados del manto sobre cada brazo
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(28, 26).addBox(-3.0F, -2.1F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(44, 26).addBox(-1.0F, -2.1F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void updateBillow(LivingEntity entity) {
        if (entity == null) {
            this.backCape.xRot = 0.22F;
            return;
        }
        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        float horizSpeed = (float) Math.hypot(dx, dz);
        float fallBoost = entity.onGround() ? 0.0F : 0.22F;
        float sway = Mth.sin(entity.tickCount * 0.14F) * 0.03F;
        float target = Mth.clamp(0.18F + horizSpeed * 1.4F + fallBoost + sway, 0.14F, 0.95F);
        this.backCape.xRot = target;
    }
}
