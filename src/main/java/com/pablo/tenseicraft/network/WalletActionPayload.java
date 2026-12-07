package com.pablo.tenseicraft.network;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.items.WantedPosterItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Paquete C2S para depositar (arrastrar y soltar en inventario) o retirar Tencs / Tencs Reales
 * de la Bolsa Virtual de dinero del jugador.
 */
public record WalletActionPayload(int action, boolean singleOrShift) implements CustomPacketPayload {

    public static final int ACTION_DEPOSIT_CARRIED = 0;
    public static final int ACTION_WITHDRAW_ROYAL = 1;
    public static final int ACTION_WITHDRAW_COMMON = 2;

    public static final Type<WalletActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "wallet_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WalletActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WalletActionPayload::action,
            ByteBufCodecs.BOOL, WalletActionPayload::singleOrShift,
            WalletActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WalletActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
            if (data == null) return;

            if (payload.action() == ACTION_DEPOSIT_CARRIED) {
                ItemStack carried = player.containerMenu.getCarried();
                if (carried.isEmpty()) return;

                long unitValue = 0L;
                if (carried.is(ModItems.TENC.get())) {
                    unitValue = 1L;
                } else if (carried.is(ModItems.ROYAL_TENC.get())) {
                    unitValue = RoyalTencItem.TENC_VALUE;
                }
                if (unitValue <= 0L) return;

                int count = payload.singleOrShift() ? 1 : carried.getCount();
                long deposited = count * unitValue;
                carried.shrink(count);
                player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                player.containerMenu.broadcastChanges();

                data.addTencsBalance(deposited);
                ModNetworking.syncReputationAndBounty(player);

                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.35F);
                player.displayClientMessage(Component.translatable(
                        "tenseicraft.wallet.deposited",
                        WantedPosterItem.formatTencs(deposited),
                        formatSignedBalance(data.getTencsBalance())), true);
                return;
            }

            long balance = data.getTencsBalance();
            if (balance <= 0L) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7F, 1.0F);
                player.displayClientMessage(Component.translatable("tenseicraft.wallet.insufficient"), true);
                return;
            }

            ItemStack carried = player.containerMenu.getCarried();
            if (!carried.isEmpty()) return;

            if (payload.action() == ACTION_WITHDRAW_ROYAL && balance >= RoyalTencItem.TENC_VALUE) {
                long maxRoyal = Math.min(64L, balance / RoyalTencItem.TENC_VALUE);
                int count = payload.singleOrShift() ? (int) maxRoyal : 1;
                long cost = count * RoyalTencItem.TENC_VALUE;
                data.addTencsBalance(-cost);
                player.containerMenu.setCarried(new ItemStack(ModItems.ROYAL_TENC.get(), count));
                player.containerMenu.broadcastChanges();
                ModNetworking.syncReputationAndBounty(player);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.25F);
                return;
            }

            // Retiro en Tencs comunes (o respaldo si saldo < 1,000)
            int count = (int) Math.min(64L, balance);
            if (count > 0) {
                data.addTencsBalance(-count);
                player.containerMenu.setCarried(new ItemStack(ModItems.TENC.get(), count));
                player.containerMenu.broadcastChanges();
                ModNetworking.syncReputationAndBounty(player);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.15F);
            }
        });
    }

    public static String formatSignedBalance(long balance) {
        if (balance < 0L) {
            return "-" + WantedPosterItem.formatTencs(Math.abs(balance));
        }
        return WantedPosterItem.formatTencs(balance);
    }
}
