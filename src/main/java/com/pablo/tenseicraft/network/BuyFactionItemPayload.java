package com.pablo.tenseicraft.network;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.data.ReputationTier;
import com.pablo.tenseicraft.economy.FactionShopCatalog;
import com.pablo.tenseicraft.economy.TencEconomyHelper;
import com.pablo.tenseicraft.entities.CourtMageEntity;
import com.pablo.tenseicraft.entities.SpiritualReaperEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S: Compra un objeto en la tienda de un Mago de la Corte o Segador Espiritual usando Tencs virtuales.
 */
public record BuyFactionItemPayload(int entityId, String shopId, String offerId) implements CustomPacketPayload {

    public static final Type<BuyFactionItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "buy_faction_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BuyFactionItemPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, BuyFactionItemPayload::entityId,
                    ByteBufCodecs.STRING_UTF8, BuyFactionItemPayload::shopId,
                    ByteBufCodecs.STRING_UTF8, BuyFactionItemPayload::offerId,
                    BuyFactionItemPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BuyFactionItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            Entity npc = player.serverLevel().getEntity(payload.entityId());
            if (npc == null || !npc.isAlive() || npc.distanceToSqr(player) > 100.0D) {
                return;
            }

            boolean validNpc = (FactionShopCatalog.SHOP_COURT_MAGES.equals(payload.shopId()) && npc instanceof CourtMageEntity)
                    || (FactionShopCatalog.SHOP_SPIRITUAL_REAPERS.equals(payload.shopId()) && npc instanceof SpiritualReaperEntity);
            if (!validNpc) return;

            PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
            if (data != null && ReputationTier.fromScore(data.getReputationScore()) == ReputationTier.PUBLIC_ENEMY) {
                player.sendSystemMessage(Component.translatable("tenseicraft.faction_shop.refused_criminal"));
                player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.9F, 1.0F);
                return;
            }

            FactionShopCatalog.ShopOffer offer = FactionShopCatalog.findOffer(payload.shopId(), payload.offerId());
            if (offer == null) return;

            long available = TencEconomyHelper.getEffectiveBalance(player);
            if (!TencEconomyHelper.spend(player, offer.tencCost())) {
                player.sendSystemMessage(Component.translatable(
                        "tenseicraft.faction_shop.not_enough_tencs",
                        WantedPosterItem.formatTencs(offer.tencCost()),
                        WalletActionPayload.formatSignedBalance(available)));
                player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.85F, 1.0F);
                return;
            }

            ItemStack bought = offer.createStack();
            Component itemName = bought.getHoverName().copy();
            int count = bought.getCount();
            if (!player.addItem(bought)) {
                player.drop(bought, false);
            }

            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.25F);
            player.sendSystemMessage(Component.translatable(
                    "tenseicraft.faction_shop.purchased",
                    count, itemName, WantedPosterItem.formatTencs(offer.tencCost())));
        });
    }
}
