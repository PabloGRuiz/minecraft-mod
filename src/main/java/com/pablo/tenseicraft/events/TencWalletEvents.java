package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.items.WantedPosterItem;
import com.pablo.tenseicraft.network.ModNetworking;
import com.pablo.tenseicraft.network.WalletActionPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Auto-depósito de Tencs y Tencs Reales en la Bolsa Virtual cuando el inventario del jugador está lleno.
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class TencWalletEvents {

    @SubscribeEvent
    public static void onItemPickupPre(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemEntity itemEntity = event.getItemEntity();
        if (itemEntity == null || itemEntity.isRemoved() || itemEntity.hasPickUpDelay()) return;

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) return;

        long unitValue = 0L;
        if (stack.is(ModItems.TENC.get())) {
            unitValue = 1L;
        } else if (stack.is(ModItems.ROYAL_TENC.get())) {
            unitValue = RoyalTencItem.TENC_VALUE;
        }
        if (unitValue <= 0L) return;

        // Si el inventario NO puede guardar el stack completo, depositarlo automáticamente en la bolsa virtual
        if (canFitFullStack(player, stack)) {
            return;
        }

        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null) return;

        long value = stack.getCount() * unitValue;
        data.addTencsBalance(value);
        itemEntity.discard();
        event.setCanPickup(TriState.FALSE);

        ModNetworking.syncReputationAndBounty(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.35F);
        player.displayClientMessage(Component.translatable(
                "tenseicraft.wallet.auto_deposited",
                WantedPosterItem.formatTencs(value),
                WalletActionPayload.formatSignedBalance(data.getTencsBalance())), true);
    }

    private static boolean canFitFullStack(ServerPlayer player, ItemStack incoming) {
        int remaining = incoming.getCount();
        int maxStack = incoming.getMaxStackSize();
        for (ItemStack slot : player.getInventory().items) {
            if (slot.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slot, incoming) && slot.getCount() < maxStack) {
                remaining -= (maxStack - slot.getCount());
                if (remaining <= 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
