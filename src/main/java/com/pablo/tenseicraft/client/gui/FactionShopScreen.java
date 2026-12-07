package com.pablo.tenseicraft.client.gui;

import com.pablo.tenseicraft.economy.FactionShopCatalog;
import com.pablo.tenseicraft.economy.TencEconomyHelper;
import com.pablo.tenseicraft.items.WantedPosterItem;
import com.pablo.tenseicraft.network.BuyFactionItemPayload;
import com.pablo.tenseicraft.network.WalletActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Interfaz de tienda de facción (Magos de la Corte y Segadores Espirituales) con scroll vertical y saldo virtual de Tencs.
 */
public class FactionShopScreen extends Screen {

    private static final int GUI_WIDTH = 340;
    private static final int ROW_HEIGHT = 34;

    private final int entityId;
    private final String shopId;
    private final String npcName;

    private int guiHeight = 250;
    private int leftPos;
    private int topPos;
    private int scrollOffset = 0;
    private int maxScroll = 0;

    public FactionShopScreen(int entityId, String shopId, String npcName) {
        super(Component.translatable(FactionShopCatalog.getTitleKey(shopId)));
        this.entityId = entityId;
        this.shopId = shopId;
        this.npcName = npcName;
    }

    @Override
    protected void init() {
        super.init();
        this.guiHeight = Mth.clamp(this.height - 32, 220, 330);
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - this.guiHeight) / 2;

        List<FactionShopCatalog.ShopOffer> offers = FactionShopCatalog.getOffers(this.shopId);
        int viewportH = getViewportHeight();
        int contentH = offers.size() * ROW_HEIGHT + 4;
        this.maxScroll = Math.max(0, contentH - viewportH);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.close_btn"), b -> this.onClose())
                .bounds(leftPos + GUI_WIDTH - 88, topPos + guiHeight - 24, 78, 18)
                .build());
    }

    private int getViewportTop() {
        return topPos + 46;
    }

    private int getViewportBottom() {
        return topPos + guiHeight - 30;
    }

    private int getViewportHeight() {
        return Math.max(40, getViewportBottom() - getViewportTop());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll > 0) {
            this.scrollOffset = Mth.clamp(this.scrollOffset - (int) (scrollY * 20), 0, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int vpTop = getViewportTop();
            int vpBottom = getViewportBottom();
            if (mouseY >= vpTop && mouseY <= vpBottom && mouseX >= leftPos + 10 && mouseX <= leftPos + GUI_WIDTH - 14) {
                Player player = Minecraft.getInstance().player;
                List<FactionShopCatalog.ShopOffer> offers = FactionShopCatalog.getOffers(this.shopId);
                for (int i = 0; i < offers.size(); i++) {
                    int rowY = vpTop + 2 + i * ROW_HEIGHT - scrollOffset;
                    int btnX = leftPos + GUI_WIDTH - 96;
                    int btnY = rowY + 6;
                    int btnW = 78;
                    int btnH = 20;
                    if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                        FactionShopCatalog.ShopOffer offer = offers.get(i);
                        if (TencEconomyHelper.canAfford(player, offer.tencCost())) {
                            PacketDistributor.sendToServer(new BuyFactionItemPayload(this.entityId, this.shopId, offer.offerId()));
                        }
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Sin desenfoque vanilla
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xB0070910);

        int accent = FactionShopCatalog.getAccentColor(this.shopId);
        guiGraphics.fill(leftPos, topPos, leftPos + GUI_WIDTH, topPos + guiHeight, 0xF210131E);
        guiGraphics.renderOutline(leftPos, topPos, GUI_WIDTH, guiHeight, accent);
        guiGraphics.renderOutline(leftPos + 2, topPos + 2, GUI_WIDTH - 4, guiHeight - 4, (accent & 0x00FFFFFF) | 0x44000000);

        // Header
        guiGraphics.drawString(font, Component.translatable(FactionShopCatalog.getTitleKey(this.shopId)), leftPos + 12, topPos + 10, 0xFFFFFFFF, true);
        guiGraphics.drawString(font, Component.translatable(FactionShopCatalog.getSubtitleKey(this.shopId)), leftPos + 12, topPos + 23, 0xFFAAAAAA, false);

        Player player = Minecraft.getInstance().player;
        long balance = TencEconomyHelper.getEffectiveBalance(player);
        boolean inDebt = balance < 0L;
        String balText = WalletActionPayload.formatSignedBalance(balance) + " T";
        Component balComp = Component.translatable(inDebt ? "tenseicraft.faction_shop.debt_label" : "tenseicraft.faction_shop.balance_label", balText);
        guiGraphics.drawString(font, balComp, leftPos + GUI_WIDTH - 12 - font.width(balComp), topPos + 10, inDebt ? 0xFFFF5555 : 0xFF55DDFF, true);

        if (this.npcName != null && !this.npcName.isEmpty()) {
            guiGraphics.drawString(font, this.npcName, leftPos + 12, topPos + guiHeight - 20, 0xFF8899AA, false);
        }

        // Divider
        guiGraphics.fill(leftPos + 10, topPos + 39, leftPos + GUI_WIDTH - 10, topPos + 40, (accent & 0x00FFFFFF) | 0x88000000);

        int vpTop = getViewportTop();
        int vpBottom = getViewportBottom();
        List<FactionShopCatalog.ShopOffer> offers = FactionShopCatalog.getOffers(this.shopId);

        ItemStack hoveredStack = ItemStack.EMPTY;

        guiGraphics.enableScissor(leftPos + 8, vpTop, leftPos + GUI_WIDTH - 8, vpBottom);
        for (int i = 0; i < offers.size(); i++) {
            FactionShopCatalog.ShopOffer offer = offers.get(i);
            int rowY = vpTop + 2 + i * ROW_HEIGHT - scrollOffset;
            if (rowY + ROW_HEIGHT < vpTop || rowY > vpBottom) {
                continue;
            }

            int rowBg = (i % 2 == 0) ? 0x301B2236 : 0x20151B2B;
            guiGraphics.fill(leftPos + 10, rowY, leftPos + GUI_WIDTH - 14, rowY + ROW_HEIGHT - 2, rowBg);
            guiGraphics.renderOutline(leftPos + 10, rowY, GUI_WIDTH - 24, ROW_HEIGHT - 2, 0x33667799);

            ItemStack stack = offer.createStack();
            int iconX = leftPos + 16;
            int iconY = rowY + 8;
            guiGraphics.renderItem(stack, iconX, iconY);
            guiGraphics.renderItemDecorations(font, stack, iconX, iconY);

            if (mouseX >= iconX && mouseX <= iconX + 16 && mouseY >= iconY && mouseY <= iconY + 16
                    && mouseY >= vpTop && mouseY <= vpBottom) {
                hoveredStack = stack;
            }

            guiGraphics.drawString(font, stack.getHoverName(), leftPos + 38, rowY + 5, 0xFFFFFFFF, false);
            guiGraphics.drawString(font, Component.translatable(offer.subtitleKey()), leftPos + 38, rowY + 17, 0xFF9AA8BC, false);

            boolean canAfford = TencEconomyHelper.canAfford(player, offer.tencCost());
            int btnX = leftPos + GUI_WIDTH - 96;
            int btnY = rowY + 6;
            int btnW = 78;
            int btnH = 20;
            boolean hoveredBtn = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH
                    && mouseY >= vpTop && mouseY <= vpBottom;

            int btnBg = !canAfford ? 0xAA2A1820 : (hoveredBtn ? 0xE0255E8A : 0xCC1A3D5C);
            int btnBorder = !canAfford ? 0xFF6E3540 : (hoveredBtn ? 0xFF77DDFF : accent);
            guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            guiGraphics.renderOutline(btnX, btnY, btnW, btnH, btnBorder);

            String priceLabel = WantedPosterItem.formatTencs(offer.tencCost()) + " T";
            guiGraphics.drawCenteredString(font, priceLabel, btnX + btnW / 2, btnY + 6, canAfford ? 0xFF55FFAA : 0xFFFF6666);
        }
        guiGraphics.disableScissor();

        if (this.maxScroll > 0) {
            RpgUiHelper.drawScrollbar(guiGraphics, leftPos + GUI_WIDTH - 11, vpTop, getViewportHeight(),
                    this.scrollOffset, this.maxScroll);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (!hoveredStack.isEmpty()) {
            guiGraphics.renderTooltip(font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
