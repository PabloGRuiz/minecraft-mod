package com.pablo.tenseicraft.client.gui;

import com.pablo.tenseicraft.client.ModKeyMappings;
import com.pablo.tenseicraft.data.GreekGod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.SpiritualSwordItem;
import com.pablo.tenseicraft.magic.SpiritualTechnique;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de recordatorio de todas las técnicas aprendidas y artes desbloqueadas
 * (Técnicas Espirituales, Espada Espiritual, Movilidad, Guardián y Bendición).
 */
public class RpgPhysicalSkillsScreen extends Screen {

    private record LearnedEntry(
            String title,
            String controlBadge,
            String subline,
            int borderColor,
            List<Component> tooltip
    ) {}

    private final Screen parentScreen;
    private static final int GUI_WIDTH = 380;
    private static final int GUI_HEIGHT = 248;
    private static final int PAGE_SIZE = 4;

    private int leftPos;
    private int topPos;
    private int activeSubTab = 0; // 0 = Técnicas Espirituales, 1 = Artes y Habilidades
    private int currentPage = 0;

    public RpgPhysicalSkillsScreen(Screen parentScreen) {
        super(Component.translatable("tenseicraft.gui.skills_title"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - GUI_HEIGHT) / 2;

        // 1. Barra superior unificada
        RpgUiHelper.addNavigationBar(this, this::addRenderableWidget, leftPos, topPos, GUI_WIDTH, RpgUiHelper.NavTab.SKILLS);

        Player player = Minecraft.getInstance().player;
        PlayerRpgData data = (player != null) ? player.getData(ModAttachments.PLAYER_RPG_DATA) : null;

        List<SpiritualTechnique> learnedSpiritual = collectLearnedSpiritual(data);
        List<LearnedEntry> learnedOther = collectLearnedOther(player, data);

        // 2. Sub-pestañas
        int tabW = 176;
        Component tab0Text = Component.literal(activeSubTab == 0 ? "§d§l" : "§7")
                .append(Component.translatable("tenseicraft.gui.skills.tab.spiritual", learnedSpiritual.size()));
        this.addRenderableWidget(Button.builder(tab0Text, b -> {
            activeSubTab = 0;
            currentPage = 0;
            this.rebuildWidgets();
        }).bounds(leftPos + 10, topPos + 43, tabW, 17)
        .tooltip(Tooltip.create(Component.translatable("tenseicraft.gui.skills.tab.spiritual_tooltip")))
        .build());

        Component tab1Text = Component.literal(activeSubTab == 1 ? "§e§l" : "§7")
                .append(Component.translatable("tenseicraft.gui.skills.tab.arts", learnedOther.size()));
        this.addRenderableWidget(Button.builder(tab1Text, b -> {
            activeSubTab = 1;
            currentPage = 0;
            this.rebuildWidgets();
        }).bounds(leftPos + 194, topPos + 43, tabW, 17)
        .tooltip(Tooltip.create(Component.translatable("tenseicraft.gui.skills.tab.arts_tooltip")))
        .build());

        // 3. Controles inferiores de paginación
        int totalItems = (activeSubTab == 0) ? learnedSpiritual.size() : learnedOther.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalItems / (double) PAGE_SIZE));
        currentPage = Math.max(0, Math.min(currentPage, totalPages - 1));

        int bottomY = topPos + GUI_HEIGHT - 24;
        Button prevBtn = Button.builder(Component.literal("§e◀"), b -> {
            if (currentPage > 0) {
                currentPage--;
                this.rebuildWidgets();
            }
        }).bounds(leftPos + 10, bottomY, 24, 17).build();
        prevBtn.active = currentPage > 0;
        this.addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal("§e▶"), b -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                this.rebuildWidgets();
            }
        }).bounds(leftPos + 92, bottomY, 24, 17).build();
        nextBtn.active = currentPage < totalPages - 1;
        this.addRenderableWidget(nextBtn);

        if (this.parentScreen != null) {
            this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.back_btn"), b -> {
                if (this.minecraft != null) {
                    this.minecraft.setScreen(this.parentScreen);
                }
            }).bounds(leftPos + GUI_WIDTH - 80, bottomY, 70, 17).build());
        }
    }

    private List<SpiritualTechnique> collectLearnedSpiritual(PlayerRpgData data) {
        List<SpiritualTechnique> list = new ArrayList<>();
        if (data == null) return list;
        for (SpiritualTechnique tech : SpiritualTechnique.values()) {
            if (data.hasSkill(tech.getId())) {
                list.add(tech);
            }
        }
        return list;
    }

    private ItemStack findSpiritualSword(Player player) {
        if (player == null) return ItemStack.EMPTY;
        if (player.getMainHandItem().getItem() instanceof SpiritualSwordItem) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().getItem() instanceof SpiritualSwordItem) {
            return player.getOffhandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof SpiritualSwordItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private List<LearnedEntry> collectLearnedOther(Player player, PlayerRpgData data) {
        List<LearnedEntry> entries = new ArrayList<>();
        if (player == null || data == null) return entries;

        ItemStack swordStack = findSpiritualSword(player);
        String dashKey = ModKeyMappings.DASH_KEY.get().getTranslatedKeyMessage().getString();
        String magicKey = ModKeyMappings.MAGIC_MODIFIER_KEY.get().getTranslatedKeyMessage().getString();
        String swordKey = ModKeyMappings.RELEASE_SWORD_KEY.get().getTranslatedKeyMessage().getString();
        String summonKey = ModKeyMappings.SUMMON_GUARDIAN_KEY.get().getTranslatedKeyMessage().getString();

        // 1. Dash 360°
        if (data.hasSkill("agility_dash")) {
            String dashCdStr = String.format(Locale.ROOT, "%.1f", data.getDashCooldownTicks(player) / 20.0f);
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.gui.skills.dash.tt_title"));
            tt.add(Component.translatable("tenseicraft.gui.skills.dash.tt_key", dashKey, dashCdStr));
            wrapLines(tt, Component.translatable("tenseicraft.gui.skills.dash.tt_desc").getString(), ChatFormatting.GRAY, 220);
            entries.add(new LearnedEntry(
                    Component.translatable("tenseicraft.gui.skills.dash.title").getString(),
                    "§e[" + dashKey + "]",
                    Component.translatable("tenseicraft.gui.skills.dash.subline", dashCdStr).getString(),
                    0xFF3A8FB7,
                    tt
            ));
        }

        // 2. Doble Salto Aéreo
        if (data.hasSkill("agility_double_jump")) {
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.gui.skills.double_jump.tt_title"));
            tt.add(Component.translatable("tenseicraft.gui.skills.double_jump.tt_ctrl"));
            wrapLines(tt, Component.translatable("tenseicraft.gui.skills.double_jump.tt_desc").getString(), ChatFormatting.GRAY, 220);
            entries.add(new LearnedEntry(
                    Component.translatable("tenseicraft.gui.skills.double_jump.title").getString(),
                    Component.translatable("tenseicraft.gui.skills.double_jump.ctrl_badge").getString(),
                    Component.translatable("tenseicraft.gui.skills.double_jump.subline").getString(),
                    0xFF45A860,
                    tt
            ));
        }

        // 3. Afinidad Espiritual
        if (data.hasSkill("magic_affinity")) {
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.gui.skills.affinity.tt_title"));
            tt.add(Component.translatable("tenseicraft.gui.skills.affinity.tt_ctrl", magicKey));
            wrapLines(tt, Component.translatable("tenseicraft.gui.skills.affinity.tt_desc").getString(), ChatFormatting.GRAY, 220);
            entries.add(new LearnedEntry(
                    Component.translatable("tenseicraft.gui.skills.affinity.title").getString(),
                    "§e[" + magicKey + "] + 1/2/3",
                    Component.translatable("tenseicraft.gui.skills.affinity.subline").getString(),
                    0xFF9C55CC,
                    tt
            ));
        }

        // 4. Espada Espiritual — Liberación
        if (data.hasReceivedSpiritualSword() || !swordStack.isEmpty()) {
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_title"));
            tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_key", swordKey));
            String subline;
            if (!swordStack.isEmpty()) {
                SpiritualSwordItem.BladeStyle style = SpiritualSwordItem.getBladeStyle(swordStack);
                SpiritualSwordItem.BladeElement elem = SpiritualSwordItem.getBladeElement(swordStack);
                SpiritualSwordItem.BladeResonance res = SpiritualSwordItem.getBladeResonance(swordStack);
                int aff = SpiritualSwordItem.getAffinity(swordStack);
                int maxAff = SpiritualSwordItem.getMaxAffinity(swordStack);
                Component styleName = Component.translatable(style.getTranslationKey());
                Component elemName = Component.translatable(elem.getTranslationKey());
                Component resName = Component.translatable(res.getTranslationKey());
                subline = Component.translatable("tenseicraft.gui.skills.sword_release.subline_equipped",
                        style.getColor().toString(), styleName, elem.getColor().toString(), elemName).getString();
                tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_style", style.getColor().toString(), styleName));
                tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_elem", elem.getColor().toString(), elemName));
                tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_res", res.getColor().toString(), resName));
                tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_aff", aff, maxAff));
            } else {
                subline = Component.translatable("tenseicraft.gui.skills.sword_release.subline_unequipped").getString();
            }
            tt.add(Component.translatable("tenseicraft.gui.skills.sword_release.tt_free_mana"));
            entries.add(new LearnedEntry(
                    Component.translatable("tenseicraft.gui.skills.sword_release.title").getString(),
                    "§e[" + swordKey + "]",
                    subline,
                    0xFFAA44CC,
                    tt
            ));
        }

        // 5. 1ª Liberación Activa
        if (data.isFirstReleaseUnlocked() || (!swordStack.isEmpty() && SpiritualSwordItem.isFirstReleaseUnlocked(swordStack))) {
            List<Component> tt = new ArrayList<>();
            String title;
            String subline;
            if (!swordStack.isEmpty()) {
                SpiritualSwordItem.BladeRelease rel = SpiritualSwordItem.getBladeRelease(swordStack);
                Component relName = Component.translatable(rel.getTranslationKey());
                String relDesc = Component.translatable(rel.getDescriptionKey()).getString();
                title = Component.translatable("tenseicraft.gui.skills.first_release.named", rel.getColor().toString(), relName).getString();
                String costLine = Component.translatable("tenseicraft.gui.skills.first_release.cost_cd",
                        (int) rel.getManaCost(), String.format(Locale.ROOT, "%.1f", rel.getCooldownTicks() / 20.0f)).getString();
                subline = Component.translatable("tenseicraft.gui.skills.first_release.subline_released", costLine).getString();
                tt.add(Component.literal(title));
                tt.add(Component.translatable("tenseicraft.gui.skills.first_release.tt_usage_released"));
                tt.add(Component.literal(costLine));
                wrapLines(tt, relDesc, ChatFormatting.GRAY, 220);
            } else {
                title = Component.translatable("tenseicraft.gui.skills.first_release.generic_title").getString();
                subline = Component.translatable("tenseicraft.gui.skills.first_release.generic_subline").getString();
                tt.add(Component.literal(title));
                tt.add(Component.translatable("tenseicraft.gui.skills.first_release.tt_usage"));
                wrapLines(tt, Component.translatable("tenseicraft.gui.skills.first_release.tt_unequipped").getString(), ChatFormatting.GRAY, 220);
            }
            entries.add(new LearnedEntry(
                    title,
                    Component.translatable("tenseicraft.gui.skills.first_release.ctrl_badge").getString(),
                    subline,
                    0xFFD4AF37,
                    tt
            ));
        }

        // 6. Guardián Espiritual
        if (data.hasChosenGuardian()) {
            String gId = data.getChosenGuardian();
            Component gName = switch (gId) {
                case "starry" -> Component.translatable("tenseicraft.guardian.starry.full");
                case "chubby" -> Component.translatable("tenseicraft.guardian.chubby.full");
                default -> Component.translatable("tenseicraft.guardian.brambi.full");
            };
            int vital = data.getGuardianVitalEnergy();
            int maxVital = PlayerRpgData.MAX_GUARDIAN_VITAL_ENERGY;
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.gui.skills.guardian.tt_title", gName));
            tt.add(Component.translatable("tenseicraft.gui.skills.guardian.tt_summon", summonKey));
            tt.add(Component.translatable("tenseicraft.gui.stats.vital_energy", vital, maxVital));
            wrapLines(tt, Component.translatable("tenseicraft.gui.skills.guardian.tt_desc").getString(), ChatFormatting.GRAY, 220);
            entries.add(new LearnedEntry(
                    Component.translatable("tenseicraft.gui.stats.guardian_named", gName).getString(),
                    "§e[" + summonKey + "]",
                    Component.translatable("tenseicraft.gui.skills.guardian.subline", vital, maxVital).getString(),
                    0xFF55A065,
                    tt
            ));
        }

        // 7. Senda de los Heraldos / Bendición Olímpica
        if (data.hasDivineBlessingUnlocked() && data.getPatronGod() != null) {
            GreekGod god = data.getPatronGod();
            if (data.hasHeraldDoublePoints()) {
                entries.add(new LearnedEntry(
                        Component.translatable("tenseicraft.gui.skills.herald.title", god.getBadge()).getString(),
                        "§a[100/200]",
                        Component.translatable("tenseicraft.gui.skills.herald.subline").getString(),
                        0xFF66CC66,
                        List.of(Component.translatable("tenseicraft.gui.skills.herald.tt"))
                ));
            }
            if (data.hasDivineGodBlessingUnlocked()) {
                int tier = GreekGod.getBlessingTier(data.getRank());
                String roman = tier == 1 ? "I" : (tier == 2 ? "II" : "III");
                List<Component> tt = new ArrayList<>();
                tt.add(Component.translatable("tenseicraft.gui.skills.supreme_herald.tt_title", god.getBadge(), god.getBlessingNameComponent(), roman));
                tt.add(Component.translatable("tenseicraft.gui.skills.supreme_herald.tt_resist"));
                for (Component detail : god.getBlessingDetailsComponents(tier)) {
                    wrapLines(tt, detail.getString(), ChatFormatting.GRAY, 220);
                }
                entries.add(new LearnedEntry(
                        Component.translatable("tenseicraft.gui.skills.supreme_herald.title", god.getBadge(), god.getBlessingNameComponent()).getString(),
                        Component.translatable("tenseicraft.gui.skills.supreme_herald.badge", roman).getString(),
                        Component.translatable("tenseicraft.gui.skills.supreme_herald.subline", god.getBlessingShortSummaryComponent()).getString(),
                        0xFFD4AF37,
                        tt
                ));
            }
        }

        return entries;
    }

    private void wrapLines(List<Component> out, String text, ChatFormatting color, int maxWidth) {
        if (text == null || text.isEmpty()) return;
        for (FormattedText ft : this.font.getSplitter().splitLines(text, maxWidth, Style.EMPTY)) {
            out.add(Component.literal(ft.getString()).withStyle(color));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyMappings.OPEN_SKILLS_KEY.get().matches(keyCode, scanCode)
                || (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode))) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xB8080A12);
        RpgUiHelper.drawPanelFrame(graphics, leftPos, topPos, GUI_WIDTH, GUI_HEIGHT);

        Player player = Minecraft.getInstance().player;
        PlayerRpgData data = (player != null) ? player.getData(ModAttachments.PLAYER_RPG_DATA) : null;

        List<SpiritualTechnique> learnedSpiritual = collectLearnedSpiritual(data);
        List<LearnedEntry> learnedOther = collectLearnedOther(player, data);

        // Sub-cabecera
        graphics.drawString(this.font, Component.translatable("tenseicraft.gui.skills.header"), leftPos + 10, topPos + 30, 0xFFFFFFFF, true);
        Component summary = Component.translatable("tenseicraft.gui.skills.summary", learnedSpiritual.size(), SpiritualTechnique.values().length, learnedOther.size());
        graphics.drawString(this.font, summary, leftPos + GUI_WIDTH - 10 - this.font.width(summary), topPos + 30, 0xFFFFFFFF, false);

        int totalItems = (activeSubTab == 0) ? learnedSpiritual.size() : learnedOther.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalItems / (double) PAGE_SIZE));
        currentPage = Math.max(0, Math.min(currentPage, totalPages - 1));

        List<Component> hoveredTooltip = null;
        int cardX = leftPos + 10;
        int cardW = GUI_WIDTH - 20;
        int cardH = 34;

        if (activeSubTab == 0) {
            if (learnedSpiritual.isEmpty()) {
                graphics.drawCenteredString(this.font, Component.translatable("tenseicraft.gui.skills.empty_spiritual_1"), leftPos + GUI_WIDTH / 2, topPos + 114, 0xFFAAAAAA);
                graphics.drawCenteredString(this.font, Component.translatable("tenseicraft.gui.skills.empty_spiritual_2"), leftPos + GUI_WIDTH / 2, topPos + 128, 0xFF888888);
            } else {
                String magicKey = ModKeyMappings.MAGIC_MODIFIER_KEY.get().getTranslatedKeyMessage().getString();
                boolean freeMana = player != null && PlayerRpgData.isHoldingReleasedSpiritualSword(player);
                int startIdx = currentPage * PAGE_SIZE;
                int endIdx = Math.min(learnedSpiritual.size(), startIdx + PAGE_SIZE);
                int itemY = topPos + 64;

                for (int i = startIdx; i < endIdx; i++) {
                    SpiritualTechnique tech = learnedSpiritual.get(i);
                    boolean hover = mouseX >= cardX && mouseX <= cardX + cardW && mouseY >= itemY && mouseY <= itemY + cardH;

                    int cardBg = hover ? 0xAA172034 : 0x66101524;
                    int outline = hover ? 0xFFE5A93C : 0xFF5D3F88;
                    graphics.fill(cardX, itemY, cardX + cardW, itemY + cardH, cardBg);
                    graphics.renderOutline(cardX, itemY, cardW, cardH, outline);

                    Component tierTag = switch (tech) {
                        case HAKUREI -> Component.translatable("tenseicraft.gui.tech_tier_short.unique");
                        case CONNECT_REALITIES, OPPRESSIVE_AURA -> Component.translatable("tenseicraft.gui.tech_tier_short.advanced");
                        case FAST_HEALING -> Component.translatable("tenseicraft.gui.tech_tier_short.intermediate");
                        default -> Component.translatable("tenseicraft.gui.tech_tier_short.beginner");
                    };
                    String rawName = (tech == SpiritualTechnique.ELEMENTAL_BALL && player != null)
                            ? SpiritualTechnique.getDynamicElementalBallNameComponent(player).getString()
                            : tech.getDisplayNameComponent().getString();
                    String compactName = rawName
                            .replace("Técnica Espiritual Nro. ", "Nº ")
                            .replace("Spiritual Technique No. ", "No. ")
                            .replace("Spiritual Technique Nº ", "Nº ")
                            .replace("Spiritual Technique #", "#");
                    String comboStr = "§e[" + magicKey + "] + " + tech.getSequenceDisplay();
                    int comboW = this.font.width(comboStr);

                    String line1Left = tierTag.getString() + " §f" + compactName;
                    graphics.drawString(this.font, RpgUiHelper.clip(this.font, line1Left, cardW - comboW - 18), cardX + 6, itemY + 5, 0xFFFFFFFF, false);
                    graphics.drawString(this.font, comboStr, cardX + cardW - 6 - comboW, itemY + 5, 0xFFFFFFFF, false);

                    float cdSec = (data != null && player != null)
                            ? data.getTechniqueCooldownTicks(player, tech) / 20.0f
                            : tech.getCooldownSeconds();
                    String cdFormatted = String.format(Locale.ROOT, "%.1f", cdSec);
                    String statsStr = (freeMana ? "§a0 MP" : "§b" + (int) tech.getManaCost() + " MP")
                            + " §8| §3" + cdFormatted + "s";
                    int statsW = this.font.width(statsStr);
                    String chantLine = "§d" + tech.getChant();
                    graphics.drawString(this.font, RpgUiHelper.clip(this.font, chantLine, cardW - statsW - 18), cardX + 6, itemY + 19, 0xFFDDDDDD, false);
                    graphics.drawString(this.font, statsStr, cardX + cardW - 6 - statsW, itemY + 19, 0xFFFFFFFF, false);

                    if (hover) {
                        List<Component> tt = new ArrayList<>();
                        tt.add(Component.literal(tech.getColor() + "" + ChatFormatting.BOLD + rawName));
                        tt.add(Component.translatable("tenseicraft.gui.skills.tt_rank_chant", tierTag, tech.getChant()));
                        tt.add(Component.translatable("tenseicraft.gui.skills.tt_combo", magicKey, tech.getSequenceDisplay()));
                        tt.add(Component.translatable(
                                freeMana ? "tenseicraft.gui.skills.tt_cost_cd_free" : "tenseicraft.gui.skills.tt_cost_cd_normal",
                                (int) tech.getManaCost(), cdFormatted));
                        wrapLines(tt, tech.getDescriptionComponent().getString(), ChatFormatting.GRAY, 220);
                        hoveredTooltip = tt;
                    }

                    itemY += 37;
                }
            }
        } else {
            if (learnedOther.isEmpty()) {
                graphics.drawCenteredString(this.font, Component.translatable("tenseicraft.gui.skills.empty_arts_1"), leftPos + GUI_WIDTH / 2, topPos + 110, 0xFFAAAAAA);
                graphics.drawCenteredString(this.font, Component.translatable("tenseicraft.gui.skills.empty_arts_2"), leftPos + GUI_WIDTH / 2, topPos + 124, 0xFF888888);
            } else {
                int startIdx = currentPage * PAGE_SIZE;
                int endIdx = Math.min(learnedOther.size(), startIdx + PAGE_SIZE);
                int itemY = topPos + 64;

                for (int i = startIdx; i < endIdx; i++) {
                    LearnedEntry entry = learnedOther.get(i);
                    boolean hover = mouseX >= cardX && mouseX <= cardX + cardW && mouseY >= itemY && mouseY <= itemY + cardH;

                    int cardBg = hover ? 0xAA172034 : 0x66101524;
                    int outline = hover ? 0xFFE5A93C : entry.borderColor();
                    graphics.fill(cardX, itemY, cardX + cardW, itemY + cardH, cardBg);
                    graphics.renderOutline(cardX, itemY, cardW, cardH, outline);

                    int ctrlW = this.font.width(entry.controlBadge());
                    graphics.drawString(this.font, RpgUiHelper.clip(this.font, entry.title(), cardW - ctrlW - 18), cardX + 6, itemY + 5, 0xFFFFFFFF, false);
                    graphics.drawString(this.font, entry.controlBadge(), cardX + cardW - 6 - ctrlW, itemY + 5, 0xFFFFFFFF, false);
                    graphics.drawString(this.font, RpgUiHelper.clip(this.font, entry.subline(), cardW - 12), cardX + 6, itemY + 19, 0xFFBBBBBB, false);

                    if (hover) {
                        hoveredTooltip = entry.tooltip();
                    }

                    itemY += 37;
                }
            }
        }

        // Barra inferior
        Component pageLabel = Component.translatable("tenseicraft.gui.page_label", currentPage + 1, totalPages);
        graphics.drawCenteredString(this.font, pageLabel, leftPos + 63, topPos + GUI_HEIGHT - 19, 0xFFFFFFFF);

        String hint = Component.translatable("tenseicraft.gui.skills.footer_hint").getString();
        int hintX = leftPos + 122;
        int maxHintW = (this.parentScreen != null) ? (GUI_WIDTH - 208) : (GUI_WIDTH - 132);
        graphics.drawString(this.font, RpgUiHelper.clip(this.font, hint, maxHintW), hintX, topPos + GUI_HEIGHT - 19, 0xFF999999, false);

        super.render(graphics, mouseX, mouseY, partialTick);

        if (hoveredTooltip != null && !hoveredTooltip.isEmpty()) {
            graphics.renderComponentTooltip(this.font, hoveredTooltip, mouseX, mouseY);
        }
    }
}
