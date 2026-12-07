package com.pablo.tenseicraft.items;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * Joya / accesorio arcano vendido por los Magos de la Corte.
 * Equipada en ranuras de Curios (anillo o collar), potencia el Maná Máximo, el Poder de Hechizo
 * y opcionalmente la Reducción de Enfriamiento de Iron's Spellbooks.
 */
public class ArcaneJewelryItem extends Item implements ICurioItem {

    private final double maxManaBonus;
    private final double spellPowerBonus;
    private final double cooldownReductionBonus;
    private final String loreKey;
    private final boolean foil;

    public ArcaneJewelryItem(Properties properties, double maxManaBonus, double spellPowerBonus,
                             double cooldownReductionBonus, String loreKey, boolean foil) {
        super(properties);
        this.maxManaBonus = maxManaBonus;
        this.spellPowerBonus = spellPowerBonus;
        this.cooldownReductionBonus = cooldownReductionBonus;
        this.loreKey = loreKey;
        this.foil = foil;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return this.foil || super.isFoil(stack);
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext slotContext, ResourceLocation id, ItemStack stack) {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = LinkedHashMultimap.create();
        if (this.maxManaBonus > 0.0D) {
            modifiers.put(
                    AttributeRegistry.MAX_MANA,
                    new AttributeModifier(id.withSuffix("_max_mana"), this.maxManaBonus, AttributeModifier.Operation.ADD_VALUE)
            );
        }
        if (this.spellPowerBonus > 0.0D) {
            modifiers.put(
                    AttributeRegistry.SPELL_POWER,
                    new AttributeModifier(id.withSuffix("_spell_power"), this.spellPowerBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            );
        }
        if (this.cooldownReductionBonus > 0.0D) {
            modifiers.put(
                    AttributeRegistry.COOLDOWN_REDUCTION,
                    new AttributeModifier(id.withSuffix("_cdr"), this.cooldownReductionBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            );
        }
        return modifiers;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        if (this.loreKey != null && !this.loreKey.isEmpty()) {
            tooltipComponents.add(Component.translatable(this.loreKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
