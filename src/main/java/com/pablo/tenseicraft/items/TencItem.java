package com.pablo.tenseicraft.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Tenc: La moneda oficial de zafiro azul del Gremio y del reino en TenseiCraft.
 */
public class TencItem extends Item {

    public TencItem() {
        super(new Item.Properties()
                .stacksTo(64)
                .rarity(Rarity.UNCOMMON));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.tenseicraft.tenc.desc").withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("item.tenseicraft.tenc.usage").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
