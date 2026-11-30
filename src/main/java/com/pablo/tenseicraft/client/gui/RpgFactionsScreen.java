package com.pablo.tenseicraft.client.gui;

import com.pablo.tenseicraft.client.ModKeyMappings;
import com.pablo.tenseicraft.data.FactionType;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Pantalla de Relaciones con las Facciones del Mundo (Gremio, Segadores, Corte, Heraldos).
 */
public class RpgFactionsScreen extends Screen {

    private final Screen parentScreen;
    private static final int GUI_WIDTH = 390;
    private static final int GUI_HEIGHT = 248;
    private int leftPos;
    private int topPos;

    public RpgFactionsScreen(Screen parentScreen) {
        super(Component.translatable("tenseicraft.gui.factions.title"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - GUI_HEIGHT) / 2;

        RpgUiHelper.addNavigationBar(this, this::addRenderableWidget, leftPos, topPos, GUI_WIDTH, RpgUiHelper.NavTab.FACTIONS);

        int bottomY = topPos + GUI_HEIGHT - 24;
        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.factions.view_quests_btn"), b -> {
            if (this.minecraft != null) {
                RpgQuestsScreen qScreen = new RpgQuestsScreen(this);
                qScreen.openFactionsTab();
                this.minecraft.setScreen(qScreen);
            }
        }).bounds(leftPos + 10, bottomY, 118, 17)
        .tooltip(Tooltip.create(Component.translatable("tenseicraft.gui.factions.view_quests_tooltip")))
        .build());

        if (this.parentScreen != null) {
            this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.back_btn"), b -> {
                if (this.minecraft != null) {
                    this.minecraft.setScreen(this.parentScreen);
                }
            }).bounds(leftPos + GUI_WIDTH - 80, bottomY, 70, 17).build());
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xB8080A12);
        RpgUiHelper.drawPanelFrame(guiGraphics, leftPos, topPos, GUI_WIDTH, GUI_HEIGHT);

        Player player = Minecraft.getInstance().player;
        PlayerRpgData data = (player != null) ? player.getData(ModAttachments.PLAYER_RPG_DATA) : null;

        guiGraphics.drawString(this.font, Component.translatable("tenseicraft.gui.factions.header"), leftPos + 10, topPos + 31, 0xFFFFD466, true);
        Component rankBadge = (data != null) ? data.getRank().getBadge() : Component.literal("F");
        Component rankInfo = Component.translatable("tenseicraft.gui.factions.rank_label", rankBadge);
        guiGraphics.drawString(this.font, rankInfo, leftPos + GUI_WIDTH - 10 - this.font.width(rankInfo), topPos + 31, 0xFFFFFFFF, false);

        FactionType[] factions = FactionType.values();
        int startX = leftPos + 10;
        int startY = topPos + 46;
        int cardW = 181;
        int cardH = 82;
        int gapX = 8;
        int gapY = 8;

        for (int i = 0; i < factions.length; i++) {
            FactionType f = factions[i];
            int col = i % 2;
            int row = i / 2;
            int cx = startX + col * (cardW + gapX);
            int cy = startY + row * (cardH + gapY);
            renderFactionCard(guiGraphics, f, data, cx, cy, cardW, cardH);
        }

        String footerHint = Component.translatable("tenseicraft.gui.factions.footer_hint").getString();
        guiGraphics.drawString(this.font, RpgUiHelper.clip(this.font, footerHint, GUI_WIDTH - 215),
                leftPos + 134, topPos + GUI_HEIGHT - 19, 0xFFAAAAAA, false);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderFactionCard(GuiGraphics g, FactionType faction, PlayerRpgData data,
                                   int x, int y, int w, int h) {
        int standing = (data != null) ? data.getFactionStanding(faction) : 0;
        int max = faction.getMaxStanding();
        Component relationTitle = faction.getRelationTitleComponent(standing);
        int nextThreshold = faction.getNextTierThreshold(standing);

        g.fill(x, y, x + w, y + h, 0x99121626);
        g.renderOutline(x, y, w, h, faction.getAccentColor());

        // Encabezado con emblema + nombre
        g.drawString(this.font, faction.getBadge(), x + 6, y + 6, 0xFFFFFFFF, true);
        String scoreText = "§f" + standing + "§7/" + max;
        g.drawString(this.font, scoreText, x + w - 6 - this.font.width(scoreText), y + 6, 0xFFFFFFFF, false);

        // Emisario / Estado de desbloqueo
        String emissaryLine = Component.translatable("tenseicraft.gui.factions.emissary_label", faction.getEmissaryComponent()).getString();
        if (faction == FactionType.SPIRITUAL_REAPERS && data != null && data.getRank().getIndex() < com.pablo.tenseicraft.data.AdventurerRank.A.getIndex()) {
            emissaryLine = Component.translatable("tenseicraft.gui.factions.reapers_locked").getString();
        } else if (faction == FactionType.COURT_MAGES && data != null && data.getRank().getIndex() < com.pablo.tenseicraft.data.AdventurerRank.D.getIndex()) {
            emissaryLine = Component.translatable("tenseicraft.gui.factions.court_locked").getString();
        } else if (faction == FactionType.HERALDS_OF_GODS && data != null && data.getPatronGod() != null) {
            emissaryLine = Component.translatable("tenseicraft.gui.factions.patron_label", data.getPatronGod().getBadge()).getString();
        }
        g.drawString(this.font, RpgUiHelper.clip(this.font, emissaryLine, w - 12), x + 6, y + 18, 0xFFAAAAAA, false);

        // Título actual de relación y barra de progreso
        String tierLine = (standing < max)
                ? Component.translatable("tenseicraft.gui.factions.tier_next", relationTitle, nextThreshold).getString()
                : Component.translatable("tenseicraft.gui.factions.tier_max", relationTitle).getString();
        g.drawString(this.font, RpgUiHelper.clip(this.font, tierLine, w - 12), x + 6, y + 30, 0xFFFFFFFF, false);

        int barX = x + 6;
        int barY = y + 42;
        int barW = w - 12;
        int barH = 6;
        g.fill(barX, barY, barX + barW, barY + barH, 0xFF1F2333);
        float pct = Math.min(1.0f, Math.max(0.0f, (float) standing / Math.max(1, max)));
        int fillW = (int) (barW * pct);
        if (fillW > 0) {
            g.fill(barX, barY, barX + fillW, barY + barH, faction.getAccentColor());
        }
        g.renderOutline(barX, barY, barW, barH, 0xFF474E6B);

        // Descripción breve abajo
        List<FormattedCharSequence> wrapped = this.font.split(Component.literal("§7").append(faction.getDescriptionComponent()), w - 12);
        int dy = y + 53;
        for (int i = 0; i < wrapped.size() && i < 2; i++) {
            g.drawString(this.font, wrapped.get(i), x + 6, dy, 0xFFBBBBBB, false);
            dy += 10;
        }
    }
}
