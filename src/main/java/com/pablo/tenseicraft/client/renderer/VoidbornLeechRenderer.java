package com.pablo.tenseicraft.client.renderer;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.client.model.VoidbornLeechModel;
import com.pablo.tenseicraft.entities.VoidbornLeechEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class VoidbornLeechRenderer extends MobRenderer<VoidbornLeechEntity, VoidbornLeechModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/voidborn_leech.png");

    public VoidbornLeechRenderer(EntityRendererProvider.Context context) {
        super(context, new VoidbornLeechModel(context.bakeLayer(VoidbornLeechModel.LAYER_LOCATION)), 0.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(VoidbornLeechEntity entity) {
        return TEXTURE;
    }
}
