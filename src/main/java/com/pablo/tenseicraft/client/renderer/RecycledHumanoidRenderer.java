package com.pablo.tenseicraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.ai.RpgCombatDuelist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.PathfinderMob;

import java.util.function.ToIntFunction;

/**
 * Renderizador reutilizable que recicla las 10 skins de jugador (Aldeanos Jóvenes + Aventureros)
 * con soporte completo para brazos Slim (3px) y Classic (4px), animaciones de duelo,
 * armaduras/sombreros de ISB, manto de caballero mágico y objetos en ambas manos.
 */
public class RecycledHumanoidRenderer<T extends PathfinderMob & RpgCombatDuelist>
        extends MobRenderer<T, RpgCombatPlayerModel<T>> {

    public static final ResourceLocation[] RECYCLED_SKINS = new ResourceLocation[] {
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/townswoman_0.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/townswoman_1.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/townswoman_2.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/young_villager_01.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/young_villager_02.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/young_villager_03.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/young_villager_04.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/adventurer_0.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/adventurer_1.png"),
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/entity/npc/adventurer_2.png")
    };

    public static final int TOTAL_RECYCLED_SKINS = RECYCLED_SKINS.length;

    private final RpgCombatPlayerModel<T> classicModel;
    private final RpgCombatPlayerModel<T> slimModel;
    private final ToIntFunction<T> skinVariantGetter;

    public RecycledHumanoidRenderer(EntityRendererProvider.Context context, ToIntFunction<T> skinVariantGetter) {
        super(context, new RpgCombatPlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        this.skinVariantGetter = skinVariantGetter;
        this.classicModel = new RpgCombatPlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slimModel = this.model;

        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));

        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(T entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int variant = Math.floorMod(skinVariantGetter.applyAsInt(entity), RECYCLED_SKINS.length);
        // Solo adventurer_0 (índice 7) es Classic (4px); todas las demás skins son Slim (3px)
        this.model = (variant == 7) ? classicModel : slimModel;
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        int variant = Math.floorMod(skinVariantGetter.applyAsInt(entity), RECYCLED_SKINS.length);
        return RECYCLED_SKINS[variant];
    }

    @Override
    protected boolean shouldShowName(T entity) {
        if (Minecraft.getInstance().screen != null) {
            return false;
        }
        return super.shouldShowName(entity);
    }
}
