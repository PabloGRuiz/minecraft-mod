package com.pablo.tenseicraft.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * Medallas Jerárquicas del Gremio de Aventureros (7 niveles de minerales acumulativos):
 * Carbón (1) -> Cobre (2) -> Hierro (3) -> Oro (4) -> Esmeralda (5) -> Diamante (6) -> Netherita (7).
 * Cada nivel otorga +10% al límite máximo de atributos (hasta +70% en Netherita) más efectos acumulativos.
 */
public class GuildMedalItem extends Item implements ICurioItem {

    public enum MedalTier {
        COAL(1, "coal", ChatFormatting.DARK_GRAY, Rarity.COMMON, false),
        COPPER(2, "copper", ChatFormatting.GOLD, Rarity.COMMON, false),
        IRON(3, "iron", ChatFormatting.GRAY, Rarity.UNCOMMON, false),
        GOLD(4, "gold", ChatFormatting.YELLOW, Rarity.UNCOMMON, false),
        EMERALD(5, "emerald", ChatFormatting.GREEN, Rarity.RARE, true),
        DIAMOND(6, "diamond", ChatFormatting.AQUA, Rarity.RARE, true),
        NETHERITE(7, "netherite", ChatFormatting.DARK_PURPLE, Rarity.EPIC, true);

        public final int level;
        public final String id;
        public final ChatFormatting color;
        public final Rarity rarity;
        public final boolean foil;

        MedalTier(int level, String id, ChatFormatting color, Rarity rarity, boolean foil) {
            this.level = level;
            this.id = id;
            this.color = color;
            this.rarity = rarity;
            this.foil = foil;
        }
    }

    private final MedalTier tier;

    public GuildMedalItem(MedalTier tier) {
        super(new Item.Properties().stacksTo(1).rarity(tier.rarity).fireResistant());
        this.tier = tier;
    }

    public MedalTier getTier() {
        return tier;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier.foil || super.isFoil(stack);
    }

    /**
     * Devuelve el nivel más alto de Medalla del Gremio equipada actualmente en Curios (0 si no lleva ninguna).
     */
    public static int getEquippedMedalTier(Player player) {
        if (player == null) return 0;
        var opt = CuriosApi.getCuriosInventory(player);
        if (opt.isEmpty()) return 0;
        int best = 0;
        var found = opt.get().findCurios(stack -> !stack.isEmpty() && stack.getItem() instanceof GuildMedalItem);
        for (var slotResult : found) {
            if (slotResult.stack().getItem() instanceof GuildMedalItem medal) {
                best = Math.max(best, medal.getTier().level);
            }
        }
        return best;
    }

    public static ItemStack createMedalForTier(int tierLevel) {
        return switch (tierLevel) {
            case 1 -> new ItemStack(ModItems.COAL_GUILD_MEDAL.get());
            case 2 -> new ItemStack(ModItems.COPPER_GUILD_MEDAL.get());
            case 3 -> new ItemStack(ModItems.IRON_GUILD_MEDAL.get());
            case 4 -> new ItemStack(ModItems.GOLD_GUILD_MEDAL.get());
            case 5 -> new ItemStack(ModItems.EMERALD_GUILD_MEDAL.get());
            case 6 -> new ItemStack(ModItems.DIAMOND_GUILD_MEDAL.get());
            case 7 -> new ItemStack(ModItems.NETHERITE_GUILD_MEDAL.get());
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int capPct = tier.level * 10;
        tooltip.add(Component.translatable("tenseicraft.medal.cap_bonus", capPct).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        tooltip.add(Component.translatable("tenseicraft.medal.effects_header").withStyle(ChatFormatting.GRAY));
        if (tier.level >= 1) tooltip.add(Component.translatable("tenseicraft.medal.effect.coal").withStyle(ChatFormatting.DARK_GRAY));
        if (tier.level >= 2) tooltip.add(Component.translatable("tenseicraft.medal.effect.copper").withStyle(ChatFormatting.GOLD));
        if (tier.level >= 3) tooltip.add(Component.translatable("tenseicraft.medal.effect.iron").withStyle(ChatFormatting.WHITE));
        if (tier.level >= 4) tooltip.add(Component.translatable("tenseicraft.medal.effect.gold").withStyle(ChatFormatting.YELLOW));
        if (tier.level >= 5) tooltip.add(Component.translatable("tenseicraft.medal.effect.emerald").withStyle(ChatFormatting.GREEN));
        if (tier.level >= 6) tooltip.add(Component.translatable("tenseicraft.medal.effect.diamond").withStyle(ChatFormatting.AQUA));
        if (tier.level >= 7) tooltip.add(Component.translatable("tenseicraft.medal.effect.netherite").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
