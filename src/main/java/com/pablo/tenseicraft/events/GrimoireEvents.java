package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.entities.GrimoireEntity;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.SpiritualSwordItem;
import com.pablo.tenseicraft.magic.GrimoireElementHelper;
import com.pablo.tenseicraft.network.ModNetworking;
import com.pablo.tenseicraft.network.SummonGrimoirePayload;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.network.EquipmentChangedPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Sincroniza el ciclo de vida del Grimorio Personal flotante y expulsa cualquier grimorio común
 * de Iron's Spells o del Segador de las ranuras activas de Curios (incluso en mundos previos).
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class GrimoireEvents {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide() || player.tickCount % 20 != 0) return;

        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null) return;

        // Despertar automático de página adicional al alcanzar Rango C (si ya posee Grimorio)
        if (data.hasCourtGrimoire() && !data.isGrimoireRankCSpellClaimed()
                && data.getRank().getIndex() >= com.pablo.tenseicraft.data.AdventurerRank.C.getIndex()) {
            GrimoireElementHelper.tryGrantRankCSpell(player, data);
        }

        // Limpiar cualquier COURT_GRIMOIRE suelto en inventario/mano (no es un objeto común)
        SummonGrimoirePayload.removeStrayGrimoires(player);

        ItemStack equippedBook = Utils.getPlayerSpellbookStack(player);
        if (equippedBook == null) {
            equippedBook = ItemStack.EMPTY;
        }
        // Bloquear/expulsar grimorios comunes o el antiguo Grimorio del Segador ya equipados
        if (!equippedBook.isEmpty() && !equippedBook.is(ModItems.COURT_GRIMOIRE.get()) && equippedBook.getItem() instanceof SpellBook) {
            ItemStack ejected = equippedBook.copy();
            Utils.setPlayerSpellbookStack(player, ItemStack.EMPTY);
            if (!player.getInventory().add(ejected)) {
                player.drop(ejected, false);
            }
            PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
            player.displayClientMessage(Component.translatable("tenseicraft.grimoire.common_sealed"), true);
            equippedBook = ItemStack.EMPTY;
        }

        if (!data.hasCourtGrimoire() || !data.isGrimoireSummoned()) {
            if (equippedBook.is(ModItems.COURT_GRIMOIRE.get())) {
                if (data.isGrimoireSummoned()) {
                    data.setGrimoireSummoned(false);
                }
                Utils.setPlayerSpellbookStack(player, ItemStack.EMPTY);
                PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
            }
            return;
        }

        // Si el Grimorio está invocado: asegurar entidad flotante + hechizos sincronizados con el elemento actual
        ServerLevel level = player.serverLevel();
        SpiritualSwordItem.BladeElement element = GrimoireElementHelper.ensurePlayerElement(player, data);

        boolean needsRebuild = !equippedBook.is(ModItems.COURT_GRIMOIRE.get());
        if (!needsRebuild) {
            var customData = equippedBook.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            String bookElem = (customData != null)
                    ? customData.copyTag().getString(GrimoireElementHelper.TAG_GRIMOIRE_ELEMENT)
                    : "";
            if (!element.getId().equals(bookElem)) {
                needsRebuild = true;
            } else {
                ISpellContainer container = ISpellContainer.get(equippedBook);
                var starter = GrimoireElementHelper.getStarterSpell(element);
                int expectedCount = GrimoireElementHelper.countExpectedGrimoireSpells(data, element);
                if (container == null
                        || (starter != null && container.getIndexForSpell(starter) < 0)
                        || container.getActiveSpellCount() != expectedCount) {
                    needsRebuild = true;
                }
            }
        }

        if (needsRebuild) {
            ItemStack rebuilt = GrimoireElementHelper.buildGrimoireStack(player, data);
            Utils.setPlayerSpellbookStack(player, rebuilt);
            PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
            ModNetworking.syncToPlayer(player);
        }

        List<GrimoireEntity> activeEntities = level.getEntitiesOfClass(
                GrimoireEntity.class,
                player.getBoundingBox().inflate(48.0),
                g -> g.isAlive() && player.getUUID().equals(g.getOwnerUUID())
        );
        if (activeEntities.isEmpty()) {
            GrimoireEntity entity = new GrimoireEntity(level, player, element);
            level.addFreshEntity(entity);
        } else if (activeEntities.size() > 1) {
            for (int i = 1; i < activeEntities.size(); i++) {
                activeEntities.get(i).discard();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data != null && data.isGrimoireSummoned()) {
            data.setGrimoireSummoned(false);
            SummonGrimoirePayload.discardPlayerGrimoires(player.serverLevel(), player);
            Utils.setPlayerSpellbookStack(player, ItemStack.EMPTY);
            PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        SummonGrimoirePayload.discardPlayerGrimoires(player.serverLevel(), player);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        resyncOnJoinOrDim(player);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        resyncOnJoinOrDim(player);
    }

    private static void resyncOnJoinOrDim(ServerPlayer player) {
        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null || !data.hasCourtGrimoire() || !data.isGrimoireSummoned()) return;

        ServerLevel level = player.serverLevel();
        SummonGrimoirePayload.discardPlayerGrimoires(level, player);
        SpiritualSwordItem.BladeElement element = GrimoireElementHelper.ensurePlayerElement(player, data);
        Utils.setPlayerSpellbookStack(player, GrimoireElementHelper.buildGrimoireStack(player, data));
        PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());

        GrimoireEntity entity = new GrimoireEntity(level, player, element);
        level.addFreshEntity(entity);
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getEntity().getItem().is(ModItems.COURT_GRIMOIRE.get())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                SummonGrimoirePayload.removeStrayGrimoires(player);
            }
        }
    }
}
