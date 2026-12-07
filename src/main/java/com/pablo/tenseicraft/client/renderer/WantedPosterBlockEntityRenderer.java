package com.pablo.tenseicraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.blocks.WantedPosterBlock;
import com.pablo.tenseicraft.blocks.WantedPosterBlockEntity;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.items.WantedPosterItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.joml.Matrix4f;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renderiza el cartel de Se Busca en pared:
 * - Pergamino envejecido + "WANTED"
 * - Cabeza del jugador obtenida de su skin real (cara + capa de sombrero)
 * - Nombre del jugador, "ONLY DEAD" y recompensa en Tencs / Tencs Reales.
 */
public class WantedPosterBlockEntityRenderer implements BlockEntityRenderer<WantedPosterBlockEntity> {

    private static final ResourceLocation POSTER_BG =
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "textures/block/wanted_poster_bg.png");

    private static final Map<String, ResourceLocation> SKIN_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> PENDING_PROFILE_LOOKUPS = ConcurrentHashMap.newKeySet();

    private final Font font;

    public WantedPosterBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(WantedPosterBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (be == null || be.getBlockState() == null) return;

        Direction facing = be.getBlockState().getValue(WantedPosterBlock.FACING);
        String targetName = be.getTargetName();
        if (targetName.isEmpty()) targetName = "UNKNOWN";
        UUID targetUuid = be.getTargetUuidParsed();
        long bounty = be.getBounty();

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);

        float yRot = switch (facing) {
            case NORTH -> 180.0F;
            case EAST -> 90.0F;
            case WEST -> 270.0F;
            default -> 0.0F; // SOUTH
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));

        // Plano del cartel pegado al muro en z = -0.48 mirando hacia +Z
        float zBg = -0.482F;
        Matrix4f bgPose = poseStack.last().pose();
        VertexConsumer bgVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(POSTER_BG));
        drawTexturedQuad(bgVc, bgPose, -0.42F, -0.47F, 0.42F, 0.47F, zBg, 0.0F, 0.0F, 1.0F, 1.0F, packedLight);

        // Retrato del rostro del jugador en el centro
        ResourceLocation skinLoc = resolvePlayerSkin(targetUuid, targetName);
        float zFace = zBg + 0.004F;
        float zHat = zBg + 0.008F;
        VertexConsumer skinVc = bufferSource.getBuffer(RenderType.entityTranslucent(skinLoc));
        Matrix4f facePose = poseStack.last().pose();

        // Cara (8,8 -> 16,16 en textura 64x64)
        drawTexturedQuad(skinVc, facePose, -0.175F, -0.095F, 0.175F, 0.255F, zFace,
                8.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, 16.0F / 64.0F, packedLight);
        // Capa superior del sombrero/pelo (40,8 -> 48,16 en textura 64x64)
        drawTexturedQuad(skinVc, facePose, -0.185F, -0.105F, 0.185F, 0.265F, zHat,
                40.0F / 64.0F, 8.0F / 64.0F, 48.0F / 64.0F, 16.0F / 64.0F, packedLight);

        // Textos en frente del pergamino
        float zText = zBg + 0.011F;
        drawCenteredText(poseStack, bufferSource, "WANTED", 0.375F, zText, 0.0155F, 0xFF7A0D0D, packedLight, true);

        // Nombre del criminal (escala automática según longitud)
        String displayUpper = targetName.toUpperCase(Locale.ROOT);
        int nameWidth = Math.max(1, this.font.width(displayUpper));
        float nameScale = Math.min(0.0115F, 0.68F / nameWidth);
        drawCenteredText(poseStack, bufferSource, displayUpper, -0.155F, zText, nameScale, 0xFF2B1B0E, packedLight, false);

        drawCenteredText(poseStack, bufferSource, "ONLY DEAD", -0.255F, zText, 0.0108F, 0xFF9E1111, packedLight, true);

        String bountyText = WantedPosterItem.formatTencs(bounty) + " TENCS";
        int bountyWidth = Math.max(1, this.font.width(bountyText));
        float bountyScale = Math.min(0.0112F, 0.72F / bountyWidth);
        drawCenteredText(poseStack, bufferSource, bountyText, -0.345F, zText, bountyScale, 0xFF9C5E00, packedLight, false);

        if (bounty >= RoyalTencItem.TENC_VALUE) {
            String royalText = "(" + WantedPosterItem.formatTencs(bounty / RoyalTencItem.TENC_VALUE) + " Royal)";
            drawCenteredText(poseStack, bufferSource, royalText, -0.415F, zText, 0.0072F, 0xFF5A3E1B, packedLight, false);
        }

        poseStack.popPose();
    }

    private void drawCenteredText(PoseStack poseStack, MultiBufferSource bufferSource, String text,
                                  float yCenter, float zOffset, float scale, int argb, int packedLight, boolean bold) {
        poseStack.pushPose();
        poseStack.translate(0.0F, yCenter, zOffset);
        // X positivo -> derecha, Y negativo -> hacia abajo al mirar hacia -Z
        poseStack.scale(scale, -scale, scale);
        int width = this.font.width(text);
        float x = -width / 2.0F;
        float y = -this.font.lineHeight / 2.0F;
        this.font.drawInBatch(
                (bold ? "§l" : "") + text,
                x, y,
                argb,
                false,
                poseStack.last().pose(),
                bufferSource,
                Font.DisplayMode.NORMAL,
                0,
                packedLight
        );
        poseStack.popPose();
    }

    private static void drawTexturedQuad(VertexConsumer vc, Matrix4f pose,
                                         float minX, float minY, float maxX, float maxY, float z,
                                         float u0, float v0, float u1, float v1, int packedLight) {
        vc.addVertex(pose, minX, maxY, z)
                .setColor(255, 255, 255, 255)
                .setUv(u0, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, minX, minY, z)
                .setColor(255, 255, 255, 255)
                .setUv(u0, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, maxX, minY, z)
                .setColor(255, 255, 255, 255)
                .setUv(u1, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, maxX, maxY, z)
                .setColor(255, 255, 255, 255)
                .setUv(u1, v0)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(0.0F, 0.0F, 1.0F);
    }

    private static ResourceLocation resolvePlayerSkin(UUID uuid, String name) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener conn = mc.getConnection();
        if (conn != null) {
            PlayerInfo info = (uuid != null) ? conn.getPlayerInfo(uuid) : null;
            if (info == null && name != null && !name.isBlank()) {
                info = conn.getPlayerInfo(name);
            }
            if (info != null) {
                ResourceLocation onlineSkin = info.getSkin().texture();
                if (name != null && !name.isBlank()) {
                    SKIN_CACHE.put(name.toLowerCase(Locale.ROOT), onlineSkin);
                }
                return onlineSkin;
            }
        }

        if (name != null && !name.isBlank()) {
            String key = name.toLowerCase(Locale.ROOT);
            ResourceLocation cached = SKIN_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
            if (PENDING_PROFILE_LOOKUPS.add(key)) {
                SkullBlockEntity.fetchGameProfile(name).thenAccept(optProfile -> {
                    optProfile.ifPresent(profile -> mc.execute(() -> {
                        ResourceLocation fetched = mc.getSkinManager().getInsecureSkin(profile).texture();
                        SKIN_CACHE.put(key, fetched);
                    }));
                });
            }
        }

        return DefaultPlayerSkin.get(uuid != null ? uuid : UUID.nameUUIDFromBytes((name != null ? name : "unknown").getBytes())).texture();
    }
}
