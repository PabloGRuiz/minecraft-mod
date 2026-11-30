package com.pablo.tenseicraft.items;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * Manto de Caballero Mágico (estilo Toros Negros de Black Clover).
 * Armadura de torso con borde dorado, cuello alto y emblema de escuadrón que potencia Maná Máximo y Poder de Hechizo.
 */
public class MagicKnightMantleItem extends ArmorItem {

    private static final ResourceLocation MOD_MANTLE_MAX_MANA =
            ResourceLocation.fromNamespaceAndPath("tenseicraft", "magic_knight_mantle_max_mana");
    private static final ResourceLocation MOD_MANTLE_SPELL_POWER =
            ResourceLocation.fromNamespaceAndPath("tenseicraft", "magic_knight_mantle_spell_power");

    private final ItemAttributeModifiers extendedModifiers;

    public MagicKnightMantleItem() {
        super(ModArmorMaterials.MAGIC_KNIGHT, Type.CHESTPLATE,
                new Item.Properties().rarity(Rarity.RARE).durability(480));
        this.extendedModifiers = super.getDefaultAttributeModifiers()
                .withModifierAdded(
                        AttributeRegistry.MAX_MANA,
                        new AttributeModifier(MOD_MANTLE_MAX_MANA, 50.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.CHEST
                )
                .withModifierAdded(
                        AttributeRegistry.SPELL_POWER,
                        new AttributeModifier(MOD_MANTLE_SPELL_POWER, 0.10D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.CHEST
                );
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return this.extendedModifiers;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers custom = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        return custom != null ? custom : this.extendedModifiers;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.tenseicraft.magic_knight_mantle.desc1"));
        tooltipComponents.add(Component.translatable("item.tenseicraft.magic_knight_mantle.desc2"));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
