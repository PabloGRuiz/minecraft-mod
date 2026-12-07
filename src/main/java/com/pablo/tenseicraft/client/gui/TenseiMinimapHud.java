package com.pablo.tenseicraft.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.entities.AliceNpcEntity;
import com.pablo.tenseicraft.entities.ElderWizardNpcEntity;
import com.pablo.tenseicraft.entities.GuildMasterNpcEntity;
import com.pablo.tenseicraft.entities.MeguNpcEntity;
import com.pablo.tenseicraft.entities.RedfoxEntity;
import com.pablo.tenseicraft.entities.ReimuNpcEntity;
import com.pablo.tenseicraft.entities.WindMasterNpcEntity;
import com.pablo.tenseicraft.entities.WorldTravelerNpcEntity;
import com.pablo.tenseicraft.mobs.BossScalingHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.List;

/**
 * Minimapa nativo de TenseiCraft:
 * - Refleja exclusivamente la topología de la superficie (color de mapa + sombreado por altura).
 * - Diseñado para integrarse con habilidades pasivas y activas del mod:
 *   - Base: solo marca al propio jugador en el centro.
 *   - Percepción Mejorada ("enhanced_perception"): revela NPCs importantes / de misión (puntos dorados).
 *   - Zona Mágica (Mana Zone) / futuras habilidades de detección: revela entidades comunes (blancos),
 *     hostiles (rojos) y jefes (morados).
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID, value = Dist.CLIENT)
public class TenseiMinimapHud {

    public static final String SKILL_ENHANCED_PERCEPTION = "enhanced_perception";

    private static final int MAP_SIZE = 92; // 92x92 bloques (1 px = 1 bloque)
    private static final int HALF_MAP = MAP_SIZE / 2;
    private static final int MARGIN = 8;
    private static final int FOOTER_HEIGHT = 14;

    private static DynamicTexture mapTexture;
    private static ResourceLocation mapTextureLocation;
    private static int lastCenterX = Integer.MIN_VALUE;
    private static int lastCenterZ = Integer.MIN_VALUE;
    private static String lastDimensionId = "";
    private static long lastBakeGameTime = Long.MIN_VALUE;

    public static int getMinimapBottomY() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return 0;
        }
        return MARGIN + MAP_SIZE + FOOTER_HEIGHT + 4;
    }

    public static int getMinimapLeftX(int guiWidth) {
        return guiWidth - MAP_SIZE - MARGIN - 2;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CHAT)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            return;
        }

        ensureTextureInitialized(mc);
        if (mapTexture == null || mapTextureLocation == null) {
            return;
        }

        int centerX = Mth.floor(player.getX());
        int centerZ = Mth.floor(player.getZ());
        String dimId = mc.level.dimension().location().toString();
        long gameTime = mc.level.getGameTime();

        // Re-genera la textura de topología solo al moverse de bloque, cambiar de dimensión o cada 20 ticks
        if (centerX != lastCenterX || centerZ != lastCenterZ || !dimId.equals(lastDimensionId) || (gameTime - lastBakeGameTime) >= 20L) {
            bakeSurfaceTopology(mc.level, centerX, centerZ);
            lastCenterX = centerX;
            lastCenterZ = centerZ;
            lastDimensionId = dimId;
            lastBakeGameTime = gameTime;
        }

        GuiGraphics gui = event.getGuiGraphics();
        Font font = mc.font;
        int screenW = gui.guiWidth();

        int frameX = screenW - MAP_SIZE - MARGIN - 2;
        int frameY = MARGIN;
        int mapX = frameX + 1;
        int mapY = frameY + 1;

        // Fondo y marco principal
        gui.fill(frameX - 1, frameY - 1, frameX + MAP_SIZE + 3, frameY + MAP_SIZE + FOOTER_HEIGHT + 3, 0xD80A0D16);
        gui.renderOutline(frameX - 1, frameY - 1, MAP_SIZE + 4, MAP_SIZE + FOOTER_HEIGHT + 4, 0xFF3E4C6B);
        gui.renderOutline(frameX, frameY, MAP_SIZE + 2, MAP_SIZE + 2, 0xFF1D2638);

        // Textura de topología de superficie
        gui.blit(mapTextureLocation, mapX, mapY, 0, 0, MAP_SIZE, MAP_SIZE, MAP_SIZE, MAP_SIZE);

        // Radar de entidades según habilidades desbloqueadas
        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
        renderEntityDots(gui, mc.level, player, rpgData, mapX, mapY);

        // Marcador del jugador (siempre visible en el centro con dirección)
        renderPlayerMarker(gui, player, mapX + HALF_MAP, mapY + HALF_MAP);

        // Puntos cardinales sutiles
        drawCardinal(gui, font, "N", mapX + HALF_MAP, mapY + 2, 0xFFFFDD66);
        drawCardinal(gui, font, "S", mapX + HALF_MAP, mapY + MAP_SIZE - 9, 0xFFCCD4E0);
        drawCardinal(gui, font, "W", mapX + 4, mapY + HALF_MAP - 4, 0xFFCCD4E0);
        drawCardinal(gui, font, "E", mapX + MAP_SIZE - 4, mapY + HALF_MAP - 4, 0xFFCCD4E0);

        // Pie con coordenadas y estado sutil de percepción
        int footerY = frameY + MAP_SIZE + 3;
        gui.fill(frameX, footerY - 1, frameX + MAP_SIZE + 2, footerY + FOOTER_HEIGHT - 1, 0xE60D111D);
        String coords = centerX + ", " + Mth.floor(player.getY()) + ", " + centerZ;
        gui.pose().pushPose();
        float textScale = 0.78F;
        gui.pose().scale(textScale, textScale, 1.0F);
        int scaledCenterX = (int) ((frameX + (MAP_SIZE + 2) / 2.0F) / textScale);
        int scaledY = (int) ((footerY + 3) / textScale);
        gui.drawCenteredString(font, Component.literal(coords), scaledCenterX, scaledY, 0xFFD8E4F2);
        gui.pose().popPose();

        // Pequeño indicador dorado en la esquina inferior izquierda del mapa si Percepción Mejorada está activa
        if (canSeeImportantNpcs(rpgData, gameTime)) {
            int dotX = mapX + 4;
            int dotY = mapY + MAP_SIZE - 7;
            gui.fill(dotX - 1, dotY - 1, dotX + 4, dotY + 4, 0xBB101420);
            gui.fill(dotX, dotY, dotX + 3, dotY + 3, 0xFFFFD700);
        }
    }

    private static void drawCardinal(GuiGraphics gui, Font font, String letter, int centerX, int y, int color) {
        gui.pose().pushPose();
        float s = 0.75F;
        gui.pose().scale(s, s, 1.0F);
        gui.drawCenteredString(font, letter, (int) (centerX / s), (int) (y / s), color);
        gui.pose().popPose();
    }

    private static void ensureTextureInitialized(Minecraft mc) {
        if (mapTexture == null) {
            mapTexture = new DynamicTexture(MAP_SIZE, MAP_SIZE, true);
            mapTextureLocation = mc.getTextureManager().register("tenseicraft_minimap_surface", mapTexture);
        }
    }

    /**
     * Genera el mapa topográfico de superficie (heightmap WORLD_SURFACE + sombreado por desnivel).
     */
    private static void bakeSurfaceTopology(Level level, int centerX, int centerZ) {
        NativeImage img = mapTexture.getPixels();
        if (img == null) return;

        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] heights = new int[MAP_SIZE * MAP_SIZE];
        int[] baseColors = new int[MAP_SIZE * MAP_SIZE];

        for (int pz = 0; pz < MAP_SIZE; pz++) {
            int wz = centerZ - HALF_MAP + pz;
            for (int px = 0; px < MAP_SIZE; px++) {
                int wx = centerX - HALF_MAP + px;
                int idx = pz * MAP_SIZE + px;

                if (!level.hasChunk(wx >> 4, wz >> 4)) {
                    heights[idx] = minY;
                    baseColors[idx] = 0x101522;
                    continue;
                }

                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                if (surfaceY < minY) {
                    heights[idx] = minY;
                    baseColors[idx] = 0x101522;
                    continue;
                }

                pos.set(wx, surfaceY, wz);
                BlockState state = level.getBlockState(pos);
                // Bajar si el bloque superior es transparente sin color de mapa (ej. aire/flores muy finas)
                while (surfaceY > minY && state.getMapColor(level, pos) == MapColor.NONE) {
                    surfaceY--;
                    pos.set(wx, surfaceY, wz);
                    state = level.getBlockState(pos);
                }

                heights[idx] = surfaceY;
                MapColor mapColor = state.getMapColor(level, pos);
                baseColors[idx] = (mapColor != MapColor.NONE) ? mapColor.col : 0x202634;
            }
        }

        // Aplicar sombreado topográfico según la diferencia de altura con los vecinos Norte y Oeste
        for (int pz = 0; pz < MAP_SIZE; pz++) {
            for (int px = 0; px < MAP_SIZE; px++) {
                int idx = pz * MAP_SIZE + px;
                int rgb = baseColors[idx];
                int h = heights[idx];
                int hNorth = (pz > 0) ? heights[(pz - 1) * MAP_SIZE + px] : h;
                int hWest = (px > 0) ? heights[pz * MAP_SIZE + (px - 1)] : h;

                int slope = (h - hNorth) + (h - hWest);
                float shade;
                if (slope > 0) {
                    shade = Math.min(1.24F, 1.0F + slope * 0.075F);
                } else if (slope < 0) {
                    shade = Math.max(0.68F, 1.0F + slope * 0.085F);
                } else {
                    // Sutil variación de altura global para percibir relieves amplios
                    shade = 0.96F + Mth.clamp((h - 64) * 0.0018F, -0.08F, 0.10F);
                }

                // Curva de nivel sutil cada 8 bloques de altura para estética topográfica
                if (h > minY && (h & 7) == 0 && (slope != 0)) {
                    shade *= 0.92F;
                }

                int r = Mth.clamp((int) (((rgb >> 16) & 0xFF) * shade), 0, 255);
                int g = Mth.clamp((int) (((rgb >> 8) & 0xFF) * shade), 0, 255);
                int b = Mth.clamp((int) ((rgb & 0xFF) * shade), 0, 255);

                // NativeImage usa formato ABGR
                int abgr = (0xFF << 24) | (b << 16) | (g << 8) | r;
                img.setPixelRGBA(px, pz, abgr);
            }
        }

        mapTexture.upload();
    }

    /**
     * Capacidades de radar desbloqueadas por habilidades del jugador.
     */
    public static boolean canSeeImportantNpcs(PlayerRpgData data, long gameTime) {
        if (data == null) return false;
        return data.hasSkill(SKILL_ENHANCED_PERCEPTION) || data.isManaZoneActive(gameTime);
    }

    public static boolean canSeeHostileAndBosses(PlayerRpgData data, long gameTime) {
        if (data == null) return false;
        return data.isManaZoneActive(gameTime);
    }

    public static boolean canSeeCommonEntities(PlayerRpgData data, long gameTime) {
        if (data == null) return false;
        return data.isManaZoneActive(gameTime);
    }

    private static boolean isImportantQuestNpc(Entity entity) {
        return entity instanceof GuildMasterNpcEntity
                || entity instanceof AliceNpcEntity
                || entity instanceof MeguNpcEntity
                || entity instanceof ElderWizardNpcEntity
                || entity instanceof RedfoxEntity
                || entity instanceof ReimuNpcEntity
                || entity instanceof WindMasterNpcEntity
                || entity instanceof WorldTravelerNpcEntity;
    }

    private static void renderEntityDots(GuiGraphics gui, Level level, Player player, PlayerRpgData rpgData, int mapX, int mapY) {
        long gameTime = level.getGameTime();
        boolean showImportantNpcs = canSeeImportantNpcs(rpgData, gameTime);
        boolean showHostilesAndBosses = canSeeHostileAndBosses(rpgData, gameTime);
        boolean showCommon = canSeeCommonEntities(rpgData, gameTime);

        if (!showImportantNpcs && !showHostilesAndBosses && !showCommon) {
            return;
        }

        double range = HALF_MAP - 2.0D;
        AABB searchBox = new AABB(
                player.getX() - range, player.getY() - 48.0D, player.getZ() - range,
                player.getX() + range, player.getY() + 48.0D, player.getZ() + range
        );

        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isInvisible());

        for (LivingEntity entity : entities) {
            int dx = Mth.floor(entity.getX() - player.getX());
            int dz = Mth.floor(entity.getZ() - player.getZ());
            if (Math.abs(dx) >= HALF_MAP - 1 || Math.abs(dz) >= HALF_MAP - 1) {
                continue;
            }

            int dotX = mapX + HALF_MAP + dx;
            int dotY = mapY + HALF_MAP + dz;

            // 1. NPCs importantes / de misión (Dorado)
            if (isImportantQuestNpc(entity)) {
                if (showImportantNpcs) {
                    drawDot(gui, dotX, dotY, 0xFFFFD700, 0xFF3A2400, 3);
                }
                continue;
            }

            // 2. Jefes (Morado, ligeramente más grande)
            if (BossScalingHandler.isBoss(entity)) {
                if (showHostilesAndBosses) {
                    drawDot(gui, dotX, dotY, 0xFFC055FF, 0xFF28083D, 4);
                }
                continue;
            }

            // 3. Entidades hostiles (Rojo)
            if (entity instanceof Monster || entity instanceof Enemy) {
                if (showHostilesAndBosses) {
                    drawDot(gui, dotX, dotY, 0xFFFF3B3B, 0xFF3A0909, 2);
                }
                continue;
            }

            // 4. Entidades comunes / neutrales (Blanco)
            if (showCommon) {
                drawDot(gui, dotX, dotY, 0xFFF2F6FF, 0xFF1A202C, 2);
            }
        }
    }

    private static void drawDot(GuiGraphics gui, int cx, int cy, int color, int borderColor, int size) {
        int half = size / 2;
        int x0 = cx - half;
        int y0 = cy - half;
        gui.fill(x0 - 1, y0 - 1, x0 + size + 1, y0 + size + 1, borderColor);
        gui.fill(x0, y0, x0 + size, y0 + size, color);
    }

    private static void renderPlayerMarker(GuiGraphics gui, Player player, int cx, int cy) {
        // Punto central cian brillante con borde oscuro
        gui.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFF0A1422);
        gui.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF44EEFF);

        // Puntero direccional de 2px según la orientación (yaw) del jugador
        // En Minecraft: yaw 0 = Sur (+Z), 90 = Oeste (-X), 180 = Norte (-Z), 270 = Este (+X)
        double rad = Math.toRadians(player.getYRot());
        double dirX = -Math.sin(rad);
        double dirZ = Math.cos(rad);
        int tipX = cx + Mth.floor(Math.round(dirX * 3.2D));
        int tipY = cy + Mth.floor(Math.round(dirZ * 3.2D));
        gui.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, 0xFF0A1422);
        gui.fill(tipX, tipY, tipX + 1, tipY + 1, 0xFFFFFFFF);
    }
}
