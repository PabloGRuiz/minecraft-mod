package com.pablo.tenseicraft.client.gui;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.client.ModKeyMappings;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.items.WantedPosterItem;
import com.pablo.tenseicraft.network.WalletActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID, value = Dist.CLIENT)
public class InventoryTabClientEvents {

    private static WeakReference<Button> activeRpgTabButton = new WeakReference<>(null);
    private static final int WALLET_W = 114;
    private static final int WALLET_H = 18;

    private static int getWalletX(InventoryScreen screen) {
        return screen.getGuiLeft();
    }

    private static int getWalletY(InventoryScreen screen) {
        return screen.getGuiTop() - 20;
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventoryScreen) {
            int left = inventoryScreen.getGuiLeft();
            int top = inventoryScreen.getGuiTop();

            Component keyLabel = ModKeyMappings.OPEN_STATS_KEY.get().getTranslatedKeyMessage();
            Button rpgTabButton = Button.builder(Component.literal("§6★ RPG"), button -> {
                Minecraft.getInstance().setScreen(new RpgStatsScreen(inventoryScreen));
            })
            .bounds(left + 118, top - 20, 58, 18)
            .tooltip(Tooltip.create(Component.translatable("tenseicraft.gui.open_stats_tooltip")
                    .append("\n").append(Component.translatable("tenseicraft.gui.key_hint", keyLabel))))
            .build();

            activeRpgTabButton = new WeakReference<>(rpgTabButton);
            event.addListener(rpgTabButton);
        } else if (event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen) {
            int left = creativeScreen.getGuiLeft();
            int top = creativeScreen.getGuiTop();

            Component keyLabel = ModKeyMappings.OPEN_STATS_KEY.get().getTranslatedKeyMessage();
            boolean inInvTab = creativeScreen.isInventoryOpen();
            int bx = inInvTab ? (left + 129) : (left + 198);
            int by = inInvTab ? (top + 18) : (top + 4);

            Button rpgTabButton = Button.builder(Component.literal("§6★ RPG"), button -> {
                Minecraft.getInstance().setScreen(new RpgStatsScreen(creativeScreen));
            })
            .bounds(bx, by, 58, 18)
            .tooltip(Tooltip.create(Component.translatable("tenseicraft.gui.open_stats_tooltip")
                    .append("\n").append(Component.translatable("tenseicraft.gui.key_hint", keyLabel))))
            .build();

            activeRpgTabButton = new WeakReference<>(rpgTabButton);
            event.addListener(rpgTabButton);
        } else {
            activeRpgTabButton = new WeakReference<>(null);
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof InventoryScreen inventoryScreen) {
            Button btn = activeRpgTabButton.get();
            if (btn != null) {
                btn.setX(inventoryScreen.getGuiLeft() + 118);
                btn.setY(inventoryScreen.getGuiTop() - 20);
            }
        } else if (event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen) {
            Button btn = activeRpgTabButton.get();
            if (btn != null) {
                if (creativeScreen.isInventoryOpen()) {
                    btn.setX(creativeScreen.getGuiLeft() + 129);
                    btn.setY(creativeScreen.getGuiTop() + 18);
                } else {
                    btn.setX(creativeScreen.getGuiLeft() + 198);
                    btn.setY(creativeScreen.getGuiTop() + 4);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen inventoryScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        PlayerRpgData data = mc.player.getData(ModAttachments.PLAYER_RPG_DATA);
        long balance = (data != null) ? data.getTencsBalance() : 0L;

        int wx = getWalletX(inventoryScreen);
        int wy = getWalletY(inventoryScreen);
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        boolean hover = mouseX >= wx && mouseX <= wx + WALLET_W && mouseY >= wy && mouseY <= wy + WALLET_H;

        ItemStack carried = inventoryScreen.getMenu().getCarried();
        boolean holdingTenc = !carried.isEmpty() && (carried.is(ModItems.TENC.get()) || carried.is(ModItems.ROYAL_TENC.get()));

        GuiGraphics g = event.getGuiGraphics();
        int bgColor = (balance < 0L)
                ? (hover ? 0xEE351014 : 0xDD240A0D)
                : (hover && holdingTenc ? 0xEE22321C : (hover ? 0xEE1A2136 : 0xDD101320));
        int borderColor = (balance < 0L)
                ? 0xFFFF4444
                : (holdingTenc ? 0xFF55FF55 : (hover ? 0xFFFFD866 : 0xFFD4AF37));

        g.fill(wx, wy, wx + WALLET_W, wy + WALLET_H, bgColor);
        g.renderOutline(wx, wy, WALLET_W, WALLET_H, borderColor);

        ItemStack iconStack = (Math.abs(balance) >= RoyalTencItem.TENC_VALUE)
                ? new ItemStack(ModItems.ROYAL_TENC.get())
                : new ItemStack(ModItems.TENC.get());
        g.renderFakeItem(iconStack, wx + 2, wy + 1);

        String balText = WalletActionPayload.formatSignedBalance(balance) + " T";
        int textColor = (balance < 0L) ? 0xFFFF5555 : 0xFFFFD866;
        g.drawString(mc.font, RpgUiHelper.clip(mc.font, balText, WALLET_W - 24), wx + 20, wy + 5, textColor, true);

        if (hover) {
            List<Component> tt = new ArrayList<>();
            tt.add(Component.translatable("tenseicraft.wallet.tooltip.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            if (balance < 0L) {
                tt.add(Component.translatable("tenseicraft.wallet.tooltip.debt",
                        WantedPosterItem.formatTencs(Math.abs(balance))).withStyle(ChatFormatting.RED));
            } else {
                tt.add(Component.translatable("tenseicraft.wallet.tooltip.balance",
                        WantedPosterItem.formatTencs(balance),
                        WantedPosterItem.formatTencs(balance / RoyalTencItem.TENC_VALUE)).withStyle(ChatFormatting.YELLOW));
            }
            tt.add(Component.translatable("tenseicraft.wallet.tooltip.drop_hint").withStyle(ChatFormatting.GREEN));
            tt.add(Component.translatable("tenseicraft.wallet.tooltip.withdraw_hint").withStyle(ChatFormatting.GRAY));
            tt.add(Component.translatable("tenseicraft.wallet.tooltip.auto_hint").withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(mc.font, tt, mouseX, mouseY);
        }
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen inventoryScreen)) return;
        if (event.getButton() != 0 && event.getButton() != 1) return;

        int wx = getWalletX(inventoryScreen);
        int wy = getWalletY(inventoryScreen);
        double mx = event.getMouseX();
        double my = event.getMouseY();
        if (mx < wx || mx > wx + WALLET_W || my < wy || my > wy + WALLET_H) {
            return;
        }

        AbstractContainerScreen<?> containerScreen = inventoryScreen;
        ItemStack carried = containerScreen.getMenu().getCarried();
        boolean isRightClick = (event.getButton() == 1);

        if (!carried.isEmpty()) {
            if (carried.is(ModItems.TENC.get()) || carried.is(ModItems.ROYAL_TENC.get())) {
                PacketDistributor.sendToServer(new WalletActionPayload(WalletActionPayload.ACTION_DEPOSIT_CARRIED, isRightClick));
                event.setCanceled(true);
            }
            return;
        }

        // Cursor vacío: retirar monedas
        boolean shiftDown = Screen.hasShiftDown();
        int action = isRightClick ? WalletActionPayload.ACTION_WITHDRAW_COMMON : WalletActionPayload.ACTION_WITHDRAW_ROYAL;
        PacketDistributor.sendToServer(new WalletActionPayload(action, shiftDown));
        event.setCanceled(true);
    }
}
