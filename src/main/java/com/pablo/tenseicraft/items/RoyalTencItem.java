package com.pablo.tenseicraft.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Tenc Real: Moneda dorada de alta denominación de TenseiCraft.
 * Equivale a 1,000 Tencs comunes.
 */
public class RoyalTencItem extends Item {

    public static final long TENC_VALUE = 1000L;

    public RoyalTencItem() {
        super(new Item.Properties()
                .stacksTo(64)
                .rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.tenseicraft.royal_tenc.desc").withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("item.tenseicraft.royal_tenc.value").withStyle(ChatFormatting.YELLOW));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
