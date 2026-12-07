package com.pablo.tenseicraft.economy;

import com.pablo.tenseicraft.items.ModItems;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * Catálogo oficial de tiendas de facción (Magos de la Corte y Segadores Espirituales).
 * Todos los precios se cobran mediante la Bolsa Virtual de Tencs (TencEconomyHelper).
 */
public final class FactionShopCatalog {

    public static final String SHOP_COURT_MAGES = "court_mages";
    public static final String SHOP_SPIRITUAL_REAPERS = "spiritual_reapers";

    public record ShopOffer(
            String offerId,
            Supplier<ItemStack> stackFactory,
            long tencCost,
            String subtitleKey
    ) {
        public ItemStack createStack() {
            return stackFactory.get();
        }
    }

    private static final List<ShopOffer> COURT_MAGE_OFFERS = List.of(
            new ShopOffer("cm_mana_crystal_ring",
                    () -> new ItemStack(ModItems.MANA_CRYSTAL_RING.get()),
                    500L, "tenseicraft.faction_shop.offer.mana_crystal_ring"),
            new ShopOffer("cm_mana_focus_pendant",
                    () -> new ItemStack(ModItems.MANA_FOCUS_PENDANT.get()),
                    1200L, "tenseicraft.faction_shop.offer.mana_focus_pendant"),
            new ShopOffer("cm_court_arcane_ring",
                    () -> new ItemStack(ModItems.COURT_ARCANE_RING.get()),
                    2200L, "tenseicraft.faction_shop.offer.court_arcane_ring"),
            new ShopOffer("cm_archmage_amethyst_amulet",
                    () -> new ItemStack(ModItems.ARCHMAGE_AMETHYST_AMULET.get()),
                    5500L, "tenseicraft.faction_shop.offer.archmage_amethyst_amulet"),
            new ShopOffer("cm_magic_knight_mantle",
                    () -> new ItemStack(ModItems.MAGIC_KNIGHT_MANTLE.get()),
                    1800L, "tenseicraft.faction_shop.offer.magic_knight_mantle"),
            new ShopOffer("cm_high_exp_bottle",
                    () -> new ItemStack(ModItems.HIGH_EXPERIENCE_BOTTLE.get(), 2),
                    350L, "tenseicraft.faction_shop.offer.high_exp_bottle")
    );

    private static final List<ShopOffer> SPIRITUAL_REAPER_OFFERS = List.of(
            new ShopOffer("sr_lesser_soul_fragment",
                    () -> new ItemStack(ModItems.LESSER_SOUL_FRAGMENT.get(), 2),
                    250L, "tenseicraft.faction_shop.offer.lesser_soul_fragment"),
            new ShopOffer("sr_resonant_soul_crystal",
                    () -> new ItemStack(ModItems.RESONANT_SOUL_CRYSTAL.get()),
                    900L, "tenseicraft.faction_shop.offer.resonant_soul_crystal"),
            new ShopOffer("sr_radiant_soul_gem",
                    () -> new ItemStack(ModItems.RADIANT_SOUL_GEM.get()),
                    3200L, "tenseicraft.faction_shop.offer.radiant_soul_gem"),
            new ShopOffer("sr_primordial_soul_core",
                    () -> new ItemStack(ModItems.PRIMORDIAL_SOUL_CORE.get()),
                    12000L, "tenseicraft.faction_shop.offer.primordial_soul_core"),
            new ShopOffer("sr_rpg_exp_bottle",
                    () -> new ItemStack(ModItems.RPG_EXPERIENCE_BOTTLE.get()),
                    1500L, "tenseicraft.faction_shop.offer.rpg_exp_bottle")
    );

    private FactionShopCatalog() {}

    public static List<ShopOffer> getOffers(String shopId) {
        if (SHOP_COURT_MAGES.equals(shopId)) {
            return COURT_MAGE_OFFERS;
        }
        if (SHOP_SPIRITUAL_REAPERS.equals(shopId)) {
            return SPIRITUAL_REAPER_OFFERS;
        }
        return List.of();
    }

    public static ShopOffer findOffer(String shopId, String offerId) {
        for (ShopOffer offer : getOffers(shopId)) {
            if (offer.offerId().equals(offerId)) {
                return offer;
            }
        }
        return null;
    }

    public static String getTitleKey(String shopId) {
        if (SHOP_COURT_MAGES.equals(shopId)) {
            return "tenseicraft.faction_shop.court_mages.title";
        }
        if (SHOP_SPIRITUAL_REAPERS.equals(shopId)) {
            return "tenseicraft.faction_shop.spiritual_reapers.title";
        }
        return "tenseicraft.faction_shop.generic.title";
    }

    public static String getSubtitleKey(String shopId) {
        if (SHOP_COURT_MAGES.equals(shopId)) {
            return "tenseicraft.faction_shop.court_mages.subtitle";
        }
        if (SHOP_SPIRITUAL_REAPERS.equals(shopId)) {
            return "tenseicraft.faction_shop.spiritual_reapers.subtitle";
        }
        return "tenseicraft.faction_shop.generic.subtitle";
    }

    public static int getAccentColor(String shopId) {
        if (SHOP_COURT_MAGES.equals(shopId)) {
            return 0xFF3B82F6; // Azul Arcano
        }
        if (SHOP_SPIRITUAL_REAPERS.equals(shopId)) {
            return 0xFFA855F7; // Púrpura Segador
        }
        return 0xFFD4AF37;
    }
}
