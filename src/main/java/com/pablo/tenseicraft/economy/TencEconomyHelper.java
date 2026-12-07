package com.pablo.tenseicraft.economy;

import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.network.ModNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Helper unificado de la economía de Tencs (Bolsa Virtual + monedas físicas en inventario).
 * - Los cobros se descuentan primero de la bolsa virtual y, si falta, de Tencs / Tencs Reales físicos.
 * - Si el jugador está en deuda (saldo virtual negativo), debe cubrir la deuda antes de poder gastar.
 * - Los premios y cobros de misiones/recompensas se acreditan directamente en la bolsa virtual.
 */
public final class TencEconomyHelper {

    private TencEconomyHelper() {}

    public static long getVirtualBalance(Player player) {
        if (player == null) return 0L;
        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        return data != null ? data.getTencsBalance() : 0L;
    }

    public static long getPhysicalTencs(Player player) {
        if (player == null) return 0L;
        long total = 0L;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            if (stack.is(ModItems.TENC.get())) {
                total += stack.getCount();
            } else if (stack.is(ModItems.ROYAL_TENC.get())) {
                total += (long) stack.getCount() * RoyalTencItem.TENC_VALUE;
            }
        }
        return total;
    }

    /**
     * Saldo efectivo combinando bolsa virtual (puede ser negativo por deuda) + monedas físicas.
     */
    public static long getEffectiveBalance(Player player) {
        return getVirtualBalance(player) + getPhysicalTencs(player);
    }

    public static boolean canAfford(Player player, long cost) {
        if (player == null) return false;
        if (cost <= 0L || player.isCreative()) return true;
        return getEffectiveBalance(player) >= cost;
    }

    /**
     * Cobra un monto en Tencs usando la bolsa virtual y, de ser necesario, monedas físicas del inventario.
     * Devuelve {@code true} si el pago fue exitoso.
     */
    public static boolean spend(ServerPlayer player, long cost) {
        if (player == null) return false;
        if (cost <= 0L || player.isCreative()) return true;

        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null) return false;

        long virtual = data.getTencsBalance();
        long physical = getPhysicalTencs(player);
        if (virtual + physical < cost) {
            return false;
        }

        // Si la bolsa virtual cubre todo el costo, solo descontamos de la bolsa virtual
        if (virtual >= cost) {
            data.addTencsBalance(-cost);
            ModNetworking.syncReputationAndBounty(player);
            return true;
        }

        // Si virtual < cost (incluso si es negativo por deuda), necesitamos cubrir (cost - virtual) desde monedas físicas
        long needFromPhysical = cost - virtual;
        long takenFromPhysical = 0L;

        // 1. Consumir Tencs comunes primero
        for (ItemStack stack : player.getInventory().items) {
            if (takenFromPhysical >= needFromPhysical) break;
            if (!stack.isEmpty() && stack.is(ModItems.TENC.get())) {
                long need = needFromPhysical - takenFromPhysical;
                int take = (int) Math.min(need, stack.getCount());
                stack.shrink(take);
                takenFromPhysical += take;
            }
        }

        // 2. Si todavía falta, consumir Tencs Reales (1,000 Tencs c/u) y devolver el vuelto a la bolsa virtual
        for (ItemStack stack : player.getInventory().items) {
            if (takenFromPhysical >= needFromPhysical) break;
            if (!stack.isEmpty() && stack.is(ModItems.ROYAL_TENC.get())) {
                long need = needFromPhysical - takenFromPhysical;
                long coinsNeeded = (need + RoyalTencItem.TENC_VALUE - 1L) / RoyalTencItem.TENC_VALUE;
                int take = (int) Math.min(coinsNeeded, stack.getCount());
                stack.shrink(take);
                takenFromPhysical += (long) take * RoyalTencItem.TENC_VALUE;
            }
        }

        // El nuevo saldo virtual refleja lo que quedó tras cubrir el costo + cualquier vuelto de Tenc Real
        long newVirtual = virtual + takenFromPhysical - cost;
        data.setTencsBalance(newVirtual);
        player.inventoryMenu.broadcastChanges();
        ModNetworking.syncReputationAndBounty(player);
        return true;
    }

    /**
     * Deposita Tencs directamente en la bolsa virtual del jugador y sincroniza al cliente.
     */
    public static void deposit(ServerPlayer player, long amount) {
        if (player == null || amount <= 0L) return;
        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null) return;
        data.addTencsBalance(amount);
        ModNetworking.syncReputationAndBounty(player);
    }
}
