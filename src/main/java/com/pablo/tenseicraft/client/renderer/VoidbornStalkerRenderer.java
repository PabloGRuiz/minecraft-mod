package com.pablo.tenseicraft.client.renderer;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.client.model.VoidbornStalkerModel;
import com.pablo.tenseicraft.entities.VoidbornStalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class VoidbornStalkerRenderer extends MobRenderer<VoidbornStalkerEntity, VoidbornStalkerModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/voidborn_stalker.png");

    public VoidbornStalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new VoidbornStalkerModel(context.bakeLayer(VoidbornStalkerModel.LAYER_LOCATION)), 0.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(VoidbornStalkerEntity entity) {
        return TEXTURE;
    }
}
