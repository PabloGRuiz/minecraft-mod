package com.pablo.tenseicraft.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.pablo.tenseicraft.client.ModKeyMappings;
import com.pablo.tenseicraft.client.map.ClientWaypointManager;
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
import com.pablo.tenseicraft.party.ClientPartyData;
import com.pablo.tenseicraft.party.PartyMemberInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Mapa interactivo en pantalla completa de TenseiCraft (tecla M):
 * - Arrastrar con clic izquierdo para desplazar.
 * - Rueda del mouse o botones +/- para hacer zoom in/out.
 * - Clic derecho sobre el mapa para crear un Waypoint personalizado o eliminar uno cercano.
 * - Muestra objetivos dorados de misiones de entrega/cartas, grupo (verde), NPCs importantes (dorado) y radar.
 */
public class WorldMapScreen extends Screen {

    private static final int TEX_W = 280;
    private static final int TEX_H = 180;
    private static final int[] WAYPOINT_PALETTE = {
            0xFFD700, // Dorado
            0x44EEFF, // Cian
            0x33FF77, // Esmeralda
            0xFF4455, // Carmesí
            0xC055FF, // Violeta
            0xFFFFFF  // Blanco
    };

    private DynamicTexture fullMapTexture;
    private ResourceLocation fullMapLocation;

    private double viewCenterX;
    private double viewCenterZ;
    private float zoom = 1.25F; // píxeles de pantalla por bloque de mundo (0.5 .. 4.0)
    private boolean dragging = false;
    private double lastDragX;
    private double lastDragY;
    private boolean dirtyTexture = true;

    private int mapLeft;
    private int mapTop;
    private int mapWidth;
    private int mapHeight;

    // Modal inline para crear Waypoint
    private boolean addingWaypoint = false;
    private int pendingWpX;
    private int pendingWpY;
    private int pendingWpZ;
    private int selectedWpColorIdx = 0;
    private EditBox wpNameBox;

    public WorldMapScreen() {
        super(Component.translatable("tenseicraft.worldmap.title"));
        Player p = Minecraft.getInstance().player;
        if (p != null) {
            this.viewCenterX = p.getX();
            this.viewCenterZ = p.getZ();
        }
    }

    @Override
    protected void init() {
        super.init();
        this.mapLeft = 18;
        this.mapTop = 26;
        this.mapWidth = Math.max(200, this.width - 36);
        this.mapHeight = Math.max(120, this.height - 54);

        if (this.fullMapTexture == null && this.minecraft != null) {
            this.fullMapTexture = new DynamicTexture(TEX_W, TEX_H, true);
            this.fullMapLocation = this.minecraft.getTextureManager().register("tenseicraft_worldmap_full", this.fullMapTexture);
        }
        this.dirtyTexture = true;

        int ctrlX = this.mapLeft + this.mapWidth - 26;
        int ctrlY = this.mapTop + 8;

        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> adjustZoom(0.35F))
                .bounds(ctrlX, ctrlY, 20, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> adjustZoom(-0.35F))
                .bounds(ctrlX, ctrlY + 21, 20, 18).build());
        this.addRenderableWidget(Button.builder(Component.literal("⌖"), b -> centerOnPlayer())
                .bounds(ctrlX, ctrlY + 42, 20, 18).build());

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.close_btn"), b -> this.onClose())
                .bounds(this.width - 78, 5, 60, 17).build());

        if (this.addingWaypoint) {
            initWaypointModalWidgets();
        }
    }

    private void initWaypointModalWidgets() {
        int modalW = 210;
        int modalH = 92;
        int mx = (this.width - modalW) / 2;
        int my = (this.height - modalH) / 2;

        this.wpNameBox = new EditBox(this.font, mx + 10, my + 24, modalW - 20, 18,
                Component.translatable("tenseicraft.worldmap.waypoint_name"));
        this.wpNameBox.setMaxLength(28);
        this.wpNameBox.setValue("Waypoint");
        this.addRenderableWidget(this.wpNameBox);
        this.setInitialFocus(this.wpNameBox);

        for (int i = 0; i < WAYPOINT_PALETTE.length; i++) {
            final int idx = i;
            this.addRenderableWidget(Button.builder(Component.literal(idx == selectedWpColorIdx ? "●" : " "), b -> {
                this.selectedWpColorIdx = idx;
                this.rebuildWidgets();
            }).bounds(mx + 10 + i * 22, my + 48, 18, 14).build());
        }

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.worldmap.save_wp"), b -> {
            String name = (this.wpNameBox != null) ? this.wpNameBox.getValue() : "Waypoint";
            ClientWaypointManager.addWaypoint(this.minecraft, name, pendingWpX, pendingWpY, pendingWpZ, WAYPOINT_PALETTE[selectedWpColorIdx]);
            if (this.minecraft != null) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3F, 0.8F));
            }
            this.addingWaypoint = false;
            this.rebuildWidgets();
        }).bounds(mx + 10, my + 68, 90, 17).build());

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.worldmap.cancel_wp"), b -> {
            this.addingWaypoint = false;
            this.rebuildWidgets();
        }).bounds(mx + modalW - 100, my + 68, 90, 17).build());
    }

    private void adjustZoom(float delta) {
        float next = Mth.clamp(this.zoom + delta, 0.45F, 4.0F);
        if (Math.abs(next - this.zoom) > 0.001F) {
            this.zoom = next;
            this.dirtyTexture = true;
        }
    }

    private void centerOnPlayer() {
        Player p = Minecraft.getInstance().player;
        if (p != null) {
            this.viewCenterX = p.getX();
            this.viewCenterZ = p.getZ();
            this.dirtyTexture = true;
        }
    }

    private double screenToWorldX(double sx) {
        return this.viewCenterX + (sx - (this.mapLeft + this.mapWidth / 2.0D)) / this.zoom;
    }

    private double screenToWorldZ(double sy) {
        return this.viewCenterZ + (sy - (this.mapTop + this.mapHeight / 2.0D)) / this.zoom;
    }

    private float worldToScreenX(double wx) {
        return (float) (this.mapLeft + this.mapWidth / 2.0D + (wx - this.viewCenterX) * this.zoom);
    }

    private float worldToScreenY(double wz) {
        return (float) (this.mapTop + this.mapHeight / 2.0D + (wz - this.viewCenterZ) * this.zoom);
    }

    private boolean isInsideMap(double mx, double my) {
        return mx >= mapLeft && mx <= mapLeft + mapWidth && my >= mapTop && my <= mapTop + mapHeight;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!addingWaypoint && isInsideMap(mouseX, mouseY)) {
            adjustZoom((float) (scrollY * 0.25F));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (addingWaypoint) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (isInsideMap(mouseX, mouseY)) {
            if (button == 0) {
                this.dragging = true;
                this.lastDragX = mouseX;
                this.lastDragY = mouseY;
                return true;
            } else if (button == 1 && this.minecraft != null) {
                // Clic derecho: si está cerca de un waypoint existente lo borra; si no, abre modal para crear uno nuevo
                for (ClientWaypointManager.Waypoint wp : ClientWaypointManager.getWaypointsForCurrentDimension(this.minecraft)) {
                    float wx = worldToScreenX(wp.x());
                    float wy = worldToScreenY(wp.z());
                    if (Math.hypot(mouseX - wx, mouseY - wy) <= 9.0D) {
                        ClientWaypointManager.removeWaypoint(this.minecraft, wp.id());
                        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 0.7F));
                        return true;
                    }
                }
                int wx = Mth.floor(screenToWorldX(mouseX));
                int wz = Mth.floor(screenToWorldZ(mouseY));
                int wy = (this.minecraft.level != null && this.minecraft.level.hasChunk(wx >> 4, wz >> 4))
                        ? this.minecraft.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz)
                        : (this.minecraft.player != null ? Mth.floor(this.minecraft.player.getY()) : 64);
                this.pendingWpX = wx;
                this.pendingWpY = wy;
                this.pendingWpZ = wz;
                this.addingWaypoint = true;
                this.rebuildWidgets();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging && button == 0 && !addingWaypoint) {
            double dx = mouseX - this.lastDragX;
            double dy = mouseY - this.lastDragY;
            this.lastDragX = mouseX;
            this.lastDragY = mouseY;
            this.viewCenterX -= dx / this.zoom;
            this.viewCenterZ -= dy / this.zoom;
            this.dirtyTexture = true;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!addingWaypoint && ModKeyMappings.OPEN_WORLD_MAP_KEY.get().matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (this.fullMapTexture != null) {
            this.fullMapTexture.close();
            this.fullMapTexture = null;
        }
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Sin desenfoque vanilla
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        Player player = mc.player;

        guiGraphics.fill(0, 0, this.width, this.height, 0xEA080B13);

        // Encabezado
        guiGraphics.drawString(this.font, Component.translatable("tenseicraft.worldmap.title"),
                this.mapLeft, 9, 0xFFFFD859, true);
        String zoomStr = String.format(Locale.ROOT, "Zoom %.2fx", this.zoom);
        guiGraphics.drawString(this.font, zoomStr, this.mapLeft + 150, 9, 0xFF9FB2CC, false);

        if (level != null && this.dirtyTexture && this.fullMapTexture != null) {
            bakeFullMapTopology(level);
            this.dirtyTexture = false;
        }

        // Marco del mapa
        guiGraphics.fill(mapLeft - 2, mapTop - 2, mapLeft + mapWidth + 2, mapTop + mapHeight + 2, 0xFF0A0E18);
        guiGraphics.renderOutline(mapLeft - 2, mapTop - 2, mapWidth + 4, mapHeight + 4, 0xFFD4AF37);
        guiGraphics.renderOutline(mapLeft - 1, mapTop - 1, mapWidth + 2, mapHeight + 2, 0xFF28344D);

        // Render de textura topográfica
        if (this.fullMapLocation != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            guiGraphics.blit(this.fullMapLocation, mapLeft, mapTop, mapWidth, mapHeight, 0.0F, 0.0F, TEX_W, TEX_H, TEX_W, TEX_H);
            RenderSystem.disableBlend();
        }

        // Overlays dentro de scissor
        guiGraphics.enableScissor(mapLeft, mapTop, mapLeft + mapWidth, mapTop + mapHeight);
        if (level != null && player != null) {
            renderEntitiesOnFullMap(guiGraphics, level, player);
            renderWaypointsAndQuests(guiGraphics, mc, player);
            renderPlayerArrow(guiGraphics, player);
        }
        guiGraphics.disableScissor();

        // Pie de controles y coordenadas del cursor
        int footerY = mapTop + mapHeight + 8;
        if (isInsideMap(mouseX, mouseY)) {
            int cx = Mth.floor(screenToWorldX(mouseX));
            int cz = Mth.floor(screenToWorldZ(mouseY));
            guiGraphics.drawString(this.font, Component.translatable("tenseicraft.worldmap.cursor_coords", cx, cz),
                    mapLeft, footerY, 0xFFE4ECF7, false);
        }
        Component helpComp = Component.translatable("tenseicraft.worldmap.controls_hint");
        guiGraphics.drawString(this.font, helpComp,
                mapLeft + mapWidth - this.font.width(helpComp), footerY, 0xFF8C9BB2, false);

        // Modal de Waypoint si está activo
        if (addingWaypoint) {
            int modalW = 210;
            int modalH = 92;
            int mx = (this.width - modalW) / 2;
            int my = (this.height - modalH) / 2;
            guiGraphics.fill(0, 0, this.width, this.height, 0x80000000);
            guiGraphics.fill(mx, my, mx + modalW, my + modalH, 0xF5111624);
            guiGraphics.renderOutline(mx, my, modalW, modalH, 0xFFD4AF37);
            guiGraphics.drawString(this.font,
                    Component.translatable("tenseicraft.worldmap.new_waypoint_header", pendingWpX, pendingWpZ),
                    mx + 10, my + 8, 0xFFFFD859, true);
            for (int i = 0; i < WAYPOINT_PALETTE.length; i++) {
                int sx = mx + 10 + i * 22;
                int sy = my + 48;
                guiGraphics.fill(sx + 2, sy + 2, sx + 16, sy + 12, 0xFF000000 | WAYPOINT_PALETTE[i]);
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void bakeFullMapTopology(Level level) {
        NativeImage img = this.fullMapTexture.getPixels();
        if (img == null) return;

        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double blocksPerTexX = (this.mapWidth / (double) TEX_W) / this.zoom;
        double blocksPerTexZ = (this.mapHeight / (double) TEX_H) / this.zoom;

        int[] heights = new int[TEX_W * TEX_H];
        int[] colors = new int[TEX_W * TEX_H];
        boolean[] water = new boolean[TEX_W * TEX_H];

        for (int pz = 0; pz < TEX_H; pz++) {
            int wz = Mth.floor(this.viewCenterZ + (pz - TEX_H / 2.0D) * blocksPerTexZ);
            for (int px = 0; px < TEX_W; px++) {
                int wx = Mth.floor(this.viewCenterX + (px - TEX_W / 2.0D) * blocksPerTexX);
                int idx = pz * TEX_W + px;

                if (!level.hasChunk(wx >> 4, wz >> 4)) {
                    heights[idx] = minY;
                    colors[idx] = ((px ^ pz) & 4) == 0 ? 0x0B0F1A : 0x0E1321;
                    continue;
                }

                int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                if (sy < minY) {
                    heights[idx] = minY;
                    colors[idx] = 0x0D121F;
                    continue;
                }

                pos.set(wx, sy, wz);
                BlockState state = level.getBlockState(pos);
                while (sy > minY && state.getMapColor(level, pos) == MapColor.NONE) {
                    sy--;
                    pos.set(wx, sy, wz);
                    state = level.getBlockState(pos);
                }

                heights[idx] = sy;
                FluidState fluid = state.getFluidState();
                if (!fluid.isEmpty() && fluid.is(FluidTags.WATER)) {
                    water[idx] = true;
                    int depth = 1;
                    while (depth < 8 && sy - depth > minY) {
                        pos.set(wx, sy - depth, wz);
                        if (!level.getFluidState(pos).is(FluidTags.WATER)) break;
                        depth++;
                    }
                    pos.set(wx, sy, wz);
                    int tint = BiomeColors.getAverageWaterColor(level, pos);
                    float df = Mth.clamp(1.06F - depth * 0.075F, 0.50F, 1.05F);
                    int r = Mth.clamp((int) (((tint >> 16) & 0xFF) * df * 0.72F), 14, 150);
                    int g = Mth.clamp((int) (((tint >> 8) & 0xFF) * df * 0.88F), 32, 200);
                    int b = Mth.clamp((int) ((tint & 0xFF) * df * 1.05F), 62, 235);
                    colors[idx] = (r << 16) | (g << 8) | b;
                } else {
                    colors[idx] = resolveBlockColor(level, pos, state);
                }
            }
        }

        for (int pz = 0; pz < TEX_H; pz++) {
            for (int px = 0; px < TEX_W; px++) {
                int idx = pz * TEX_W + px;
                int rgb = colors[idx];
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                if (!water[idx] && heights[idx] > minY) {
                    int h = heights[idx];
                    int hN = (pz > 0) ? heights[(pz - 1) * TEX_W + px] : h;
                    int hW = (px > 0) ? heights[pz * TEX_W + (px - 1)] : h;
                    int slope = (h - hN) + (h - hW);
                    float shade = (slope > 0) ? Math.min(1.24F, 1.0F + slope * 0.068F)
                            : (slope < 0 ? Math.max(0.68F, 1.0F + slope * 0.078F) : 0.98F);
                    if ((h % 8 == 0) && slope != 0) shade *= 0.92F;
                    r = Mth.clamp((int) (r * shade), 0, 255);
                    g = Mth.clamp((int) (g * shade), 0, 255);
                    b = Mth.clamp((int) (b * shade), 0, 255);
                }

                int abgr = (0xFF << 24) | (b << 16) | (g << 8) | r;
                img.setPixelRGBA(px, pz, abgr);
            }
        }
        this.fullMapTexture.upload();
    }

    private static int resolveBlockColor(Level level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)) {
            int c1 = BiomeColors.getAverageGrassColor(level, pos);
            int r = (int) (((c1 >> 16) & 0xFF) * 0.78F + 78 * 0.22F);
            int g = (int) (((c1 >> 8) & 0xFF) * 0.78F + 142 * 0.22F);
            int b = (int) ((c1 & 0xFF) * 0.78F + 58 * 0.22F);
            return (Mth.clamp(r, 0, 255) << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(b, 0, 255);
        }
        if (state.is(BlockTags.LEAVES)) {
            int c1 = BiomeColors.getAverageFoliageColor(level, pos);
            int r = (int) (((c1 >> 16) & 0xFF) * 0.72F + 47 * 0.28F);
            int g = (int) (((c1 >> 8) & 0xFF) * 0.72F + 107 * 0.28F);
            int b = (int) ((c1 & 0xFF) * 0.72F + 40 * 0.28F);
            return (Mth.clamp(r, 0, 255) << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(b, 0, 255);
        }
        MapColor mc = state.getMapColor(level, pos);
        return (mc != MapColor.NONE) ? mc.col : 0x242B3A;
    }

    private void renderEntitiesOnFullMap(GuiGraphics gui, Level level, Player player) {
        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
        long gameTime = level.getGameTime();
        boolean showNpcs = TenseiMinimapHud.canSeeImportantNpcs(rpgData, gameTime);
        boolean showHostiles = TenseiMinimapHud.canSeeHostileAndBosses(rpgData, gameTime);
        boolean showCommon = TenseiMinimapHud.canSeeCommonEntities(rpgData, gameTime);

        Set<UUID> partyUuids = new HashSet<>();
        if (ClientPartyData.isInParty()) {
            for (PartyMemberInfo info : ClientPartyData.getMembers()) {
                if (info != null && info.uuid() != null) partyUuids.add(info.uuid());
            }
        }
        boolean showParty = !partyUuids.isEmpty();
        if (!showParty && !showNpcs && !showHostiles && !showCommon) return;

        double searchR = 160.0D;
        AABB box = new AABB(player.getX() - searchR, player.getY() - 64.0D, player.getZ() - searchR,
                player.getX() + searchR, player.getY() + 64.0D, player.getZ() + searchR);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isInvisible());

        for (LivingEntity e : list) {
            int sx = Math.round(worldToScreenX(e.getX()));
            int sy = Math.round(worldToScreenY(e.getZ()));
            if (sx < mapLeft || sx > mapLeft + mapWidth || sy < mapTop || sy > mapTop + mapHeight) continue;

            if (showParty && partyUuids.contains(e.getUUID())) {
                gui.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFF06381A);
                gui.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF33FF77);
                continue;
            }
            if (isImportantNpc(e)) {
                if (showNpcs) {
                    drawDiamond(gui, sx, sy, 3, 0xFFFFD700, 0xFF422600);
                }
                continue;
            }
            if (BossScalingHandler.isBoss(e)) {
                if (showHostiles) {
                    drawDiamond(gui, sx, sy, 4, 0xFFC055FF, 0xFF28063F);
                }
                continue;
            }
            if (e instanceof Monster || e instanceof Enemy) {
                if (showHostiles) {
                    gui.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF3E0808);
                    gui.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFFF3B3B);
                }
                continue;
            }
            if (showCommon) {
                gui.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFF0F5FF);
            }
        }
    }

    private void renderWaypointsAndQuests(GuiGraphics gui, Minecraft mc, Player player) {
        // 1. Waypoints personalizados
        for (ClientWaypointManager.Waypoint wp : ClientWaypointManager.getWaypointsForCurrentDimension(mc)) {
            int sx = Math.round(worldToScreenX(wp.x()));
            int sy = Math.round(worldToScreenY(wp.z()));
            if (sx < mapLeft - 20 || sx > mapLeft + mapWidth + 20 || sy < mapTop - 20 || sy > mapTop + mapHeight + 20) continue;

            int argb = 0xFF000000 | wp.colorRgb();
            drawDiamond(gui, sx, sy, 4, argb, 0xFF0D111A);
            gui.pose().pushPose();
            float s = 0.78F;
            gui.pose().scale(s, s, 1.0F);
            gui.drawCenteredString(this.font, wp.name(), Math.round(sx / s), Math.round((sy - 13) / s), argb);
            gui.pose().popPose();
        }

        // 2. Objetivos dorados de misiones de entrega / cartas (símbolo dorado especial ★)
        for (ClientWaypointManager.QuestObjectiveMarker obj : ClientWaypointManager.getActiveQuestObjectives(player)) {
            int sx = Math.round(worldToScreenX(obj.x()));
            int sy = Math.round(worldToScreenY(obj.z()));
            drawDiamond(gui, sx, sy, 5, 0xFFFFD700, 0xFF4A2500);
            gui.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFFFF8C2);

            int dist = (int) Math.round(Math.hypot(obj.x() - player.getX(), obj.z() - player.getZ()));
            String tag = "★ " + obj.label() + " (" + dist + "m)";
            gui.pose().pushPose();
            float s = 0.80F;
            gui.pose().scale(s, s, 1.0F);
            gui.drawCenteredString(this.font, tag, Math.round(sx / s), Math.round((sy - 15) / s), 0xFFFFEA66);
            gui.pose().popPose();
        }
    }

    private void renderPlayerArrow(GuiGraphics gui, Player player) {
        float sx = worldToScreenX(player.getX());
        float sy = worldToScreenY(player.getZ());
        gui.pose().pushPose();
        gui.pose().translate(sx, sy, 0.0F);
        gui.pose().mulPose(Axis.ZP.rotationDegrees(player.getYRot() + 180.0F));
        gui.fill(-2, -5, 3, 2, 0xCC06101E);
        gui.fill(-3, 0, 4, 4, 0xCC06101E);
        gui.fill(-1, -5, 2, -2, 0xFFFFFFFF);
        gui.fill(-2, -2, 3, 1, 0xFF55EEFF);
        gui.fill(-3, 1, 4, 3, 0xFF22B8E8);
        gui.pose().popPose();
    }

    private static void drawDiamond(GuiGraphics gui, int cx, int cy, int radius, int color, int borderColor) {
        int br = radius + 1;
        for (int dy = -br; dy <= br; dy++) {
            int span = br - Math.abs(dy);
            gui.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, borderColor);
        }
        for (int dy = -radius; dy <= radius; dy++) {
            int span = radius - Math.abs(dy);
            gui.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, color);
        }
    }

    private static boolean isImportantNpc(Entity entity) {
        return entity instanceof GuildMasterNpcEntity
                || entity instanceof AliceNpcEntity
                || entity instanceof MeguNpcEntity
                || entity instanceof ElderWizardNpcEntity
                || entity instanceof RedfoxEntity
                || entity instanceof ReimuNpcEntity
                || entity instanceof WindMasterNpcEntity
                || entity instanceof WorldTravelerNpcEntity;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
