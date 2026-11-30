package com.pablo.tenseicraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.client.model.VoidbornLeechModel;
import com.pablo.tenseicraft.entities.VoidbornLeechEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class VoidbornLeechRenderer extends MobRenderer<VoidbornLeechEntity, VoidbornLeechModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/voidborn_leech.png");

    public VoidbornLeechRenderer(EntityRendererProvider.Context context) {
        super(context, new VoidbornLeechModel(context.bakeLayer(VoidbornLeechModel.LAYER_LOCATION)), 0.55F);
    }

    @Override
    protected void scale(VoidbornLeechEntity entity, PoseStack poseStack, float partialTickTime) {
        float swell = entity.getSwelling(partialTickTime);
        float pulse = 1.0F + Mth.sin(swell * 100.0F) * swell * 0.01F;
        swell = Mth.clamp(swell, 0.0F, 1.0F);
        swell *= swell;
        swell *= swell;
        float xzScale = (1.0F + swell * 0.42F) * pulse;
        float yScale = (1.0F + swell * 0.16F) / pulse;
        poseStack.scale(xzScale, yScale, xzScale);
    }

    @Override
    protected float getWhiteOverlayProgress(VoidbornLeechEntity entity, float partialTicks) {
        float swell = entity.getSwelling(partialTicks);
        return (int) (swell * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(swell, 0.5F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(VoidbornLeechEntity entity) {
        return TEXTURE;
    }
}
