package com.pablo.tenseicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.GreekGod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.data.StatType;
import com.pablo.tenseicraft.events.ModAttributesHandler;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.network.ModNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class RpgKitCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher(), "tenseikit");
        register(event.getDispatcher(), "tckit");
        register(event.getDispatcher(), "kit");
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, String commandName) {
        LiteralArgumentBuilder<CommandSourceStack> cmd = Commands.literal(commandName)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    giveTestKit(player);
                    return 1;
                });

        dispatcher.register(cmd);
    }

    public static void giveTestKit(ServerPlayer player) {
        // 1. Configurar Progreso RPG: Rango D de Aventurero, Nivel 30 (mínimo de Rango D) y sus puntos libres sin asignar
        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data != null) {
            data.rollBirthStatsIfNeeded(player.getRandom());

            data.setDivineBlessingUnlocked(true);
            if (data.getPatronGodId().isEmpty()) {
                data.setPatronGodId(GreekGod.ARES.getId());
            }

            data.setRank(AdventurerRank.D);
            data.setGuildRegistered(true);
            data.setReceivedAdventurerCard(true);

            // Nivel RPG 30 (mínimo de Rango D -> 29 puntos libres correspondientes al rango)
            data.setRpgLevel(30);
            data.setRpgXp(0);

            data.resetAllocatedPoints();
            data.setLifePoints(StatType.FORTITUDE, 0);
            data.setLifePoints(StatType.DEXTERITY, 0);
            data.setLifePoints(StatType.SPIRIT, 0);
            data.setLifePoints(StatType.LUCK, 0);
            data.setBonusPendingPoints(0);

            ModAttributesHandler.updatePlayerAttributes(player);
            data.setCurrentMana(player, data.getMaxMana(player));
            data.setLastReleasedManaCap(data.getMaxMana(player));
            ModNetworking.syncToPlayer(player);
            ModNetworking.syncMana(player);
        }

        // Sincronizar nivel de experiencia vanilla mínimo al de Rango D (30)
        player.setExperienceLevels(Math.max(player.experienceLevel, 30));

        // 2. Armadura completa de Hierro y Escudo
        equipOrGive(player, EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        equipOrGive(player, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        equipOrGive(player, EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        equipOrGive(player, EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        equipOrGive(player, EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        // 3. Set completo de herramientas de Hierro (Espada, Pico, Hacha, Pala y Azada)
        equipOrGive(player, EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        giveItem(player, new ItemStack(Items.IRON_PICKAXE));
        giveItem(player, new ItemStack(Items.IRON_AXE));
        giveItem(player, new ItemStack(Items.IRON_SHOVEL));
        giveItem(player, new ItemStack(Items.IRON_HOE));

        // 4. Comida y un par de pociones de experiencia propias del mod
        giveItem(player, new ItemStack(Items.COOKED_BEEF, 32));
        giveItem(player, new ItemStack(ModItems.RPG_EXPERIENCE_BOTTLE.get(), 2));
        giveItem(player, new ItemStack(ModItems.HIGH_EXPERIENCE_BOTTLE.get(), 2));

        // Efectos sonoros y retroalimentación en chat
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.0F);

        int pendingPoints = (data != null) ? data.getPendingPointsCount() : 29;
        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.title"));
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.rank", AdventurerRank.D.getBadge()));
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.points", pendingPoints));
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.armor"));
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.tools"));
        player.sendSystemMessage(Component.translatable("tenseicraft.cmd.kit.provisions"));
        player.sendSystemMessage(Component.empty());
    }

    private static void equipOrGive(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        if (player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);
        } else {
            giveItem(player, stack);
        }
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        boolean added = player.getInventory().add(stack);
        if (!added || !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }
}
