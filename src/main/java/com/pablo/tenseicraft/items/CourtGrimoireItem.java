package com.pablo.tenseicraft.items;

import com.pablo.tenseicraft.magic.GrimoireElementHelper;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;

/**
 * Grimorio Personal de la Corte (estilo Black Clover).
 * Único por jugador, indestructible e invocable únicamente mediante la tecla [X].
 */
public class CourtGrimoireItem extends SpellBook {

    public CourtGrimoireItem() {
        super(10, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            CompoundTag tag = cd.copyTag();
            String elemId = tag.getString(GrimoireElementHelper.TAG_GRIMOIRE_ELEMENT);
            SpiritualSwordItem.BladeElement elem = SpiritualSwordItem.BladeElement.byId(elemId);
            if (elem != null && elem != SpiritualSwordItem.BladeElement.NONE) {
                return Component.translatable("item.tenseicraft.court_grimoire")
                        .withStyle(elem.getColor(), ChatFormatting.BOLD)
                        .append(Component.literal(" [").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable(elem.getTranslationKey()).withStyle(elem.getColor()))
                        .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return Component.translatable("item.tenseicraft.court_grimoire")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            CompoundTag tag = cd.copyTag();
            String owner = tag.getString(GrimoireElementHelper.TAG_GRIMOIRE_OWNER_NAME);
            String elemId = tag.getString(GrimoireElementHelper.TAG_GRIMOIRE_ELEMENT);
            SpiritualSwordItem.BladeElement elem = SpiritualSwordItem.BladeElement.byId(elemId);
            if (!owner.isEmpty()) {
                tooltipComponents.add(Component.translatable("item.tenseicraft.court_grimoire.owner", owner));
            }
            if (elem != null && elem != SpiritualSwordItem.BladeElement.NONE) {
                tooltipComponents.add(Component.translatable("item.tenseicraft.court_grimoire.element",
                        Component.translatable(elem.getTranslationKey()).withStyle(elem.getColor())));
            }
        }
        tooltipComponents.add(Component.translatable("item.tenseicraft.court_grimoire.summon_hint"));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
