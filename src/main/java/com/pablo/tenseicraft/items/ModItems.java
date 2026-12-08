package com.pablo.tenseicraft.items;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.ModEntities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TenseiCraftMod.MOD_ID);

    // Amuleto de Experiencia (Accesorio Curios para la ranura 'necklace' o 'charm')
    public static final DeferredItem<Item> EXPERIENCE_AMULET = ITEMS.register("experience_amulet",
            () -> new ExperienceAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Anillo de Fuerza Ancestral (Accesorio Curios para la ranura 'ring')
    public static final DeferredItem<Item> ANCIENT_RING = ITEMS.register("ancient_ring",
            () -> new AncientRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Anillo del Guerrero (Accesorio Evolutivo con Autoataque)
    public static final DeferredItem<Item> WARRIOR_RING = ITEMS.register("warrior_ring",
            () -> new WarriorRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Huevo generador de NPC Aventurero
    public static final DeferredItem<Item> ADVENTURER_SPAWN_EGG = ITEMS.register("adventurer_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.ADVENTURER_NPC,
                    0x2B3D52, // Primario (Azul acero)
                    0xD4AF37, // Secundario (Dorado)
                    new Item.Properties()));

    // Huevo generador de NPC Aldeana
    public static final DeferredItem<Item> TOWNSWOMAN_SPAWN_EGG = ITEMS.register("townswoman_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.TOWNSWOMAN_NPC,
                    0xBD8B72, // Primario (Terracota cálido)
                    0x55A065, // Secundario (Verde esmeralda / lazo)
                    new Item.Properties()));

    // Huevo generador de Bandido
    public static final DeferredItem<Item> BANDIT_SPAWN_EGG = ITEMS.register("bandit_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.BANDIT,
                    0x36393E, // Primario (Gris oscuro forajido)
                    0x9E1F27, // Secundario (Rojo carmesí bandana)
                    new Item.Properties()));

    // Huevo generador de Undead Adventurer Boss
    public static final DeferredItem<Item> UNDEAD_ADVENTURER_SPAWN_EGG = ITEMS.register("undead_adventurer_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.UNDEAD_ADVENTURER,
                    0x1B122C, // Primario (Morado oscuro sepulcral)
                    0x9B2226, // Secundario (Rojo sangre espectral)
                    new Item.Properties()));

    // Huevo generador de Wind Master Boss (Kaelen)
    public static final DeferredItem<Item> WIND_MASTER_SPAWN_EGG = ITEMS.register("wind_master_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.WIND_MASTER,
                    0x2E5A36, // Primario (Verde esmeralda viento)
                    0xE6C35C, // Secundario (Dorado ágil)
                    new Item.Properties()));

    // Huevo generador de Guild Master (Maestro del Gremio)
    public static final DeferredItem<Item> GUILD_MASTER_SPAWN_EGG = ITEMS.register("guild_master_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.GUILD_MASTER,
                    0xD4AF37, // Primario (Dorado de gremio)
                    0x2C3E50, // Secundario (Azul marino solemne)
                    new Item.Properties()));

    // Huevo generador de Alice (Ingeniera de los Segadores Espirituales)
    public static final DeferredItem<Item> ALICE_SPAWN_EGG = ITEMS.register("alice_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.ALICE,
                    0x6A0DAD, // Primario (Púrpura Segador)
                    0xE6E6FA, // Secundario (Lavanda etéreo)
                    new Item.Properties()));

    // Espada Espiritual (Hoja Despierta)
    public static final DeferredItem<Item> SPIRITUAL_SWORD = ITEMS.register("spiritual_sword",
            () -> new SpiritualSwordItem(new Item.Properties()));

    // Pergamino de Escape del Abismo
    public static final DeferredItem<Item> ESCAPE_SCROLL = ITEMS.register("escape_scroll",
            EscapeScrollItem::new);

    // Tarjeta de Aventurero (Documento de Identificación y Ficha Oficial del Gremio)
    public static final DeferredItem<Item> ADVENTURER_CARD = ITEMS.register("adventurer_card",
            () -> new AdventurerCardItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // Bastón del Patrón (Overseer's Cane)
    public static final DeferredItem<Item> OVERSEER_CANE = ITEMS.register("overseer_cane",
            () -> new OverseerCaneItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Espada Espiritual Despertada del Cultista (Shadowblade)
    public static final DeferredItem<Item> CULTIST_SPIRITUAL_SWORD = ITEMS.register("cultist_spiritual_sword",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE,
                    new Item.Properties().attributes(
                            net.minecraft.world.item.SwordItem.createAttributes(net.minecraft.world.item.Tiers.NETHERITE, 8, -2.4f)
                    ).component(net.minecraft.core.component.DataComponents.UNBREAKABLE,
                            new net.minecraft.world.item.component.Unbreakable(true))
                    .rarity(Rarity.EPIC)));

    // Huevo generador de Cultista (Jefe Hazard)
    public static final DeferredItem<Item> CULTIST_SPAWN_EGG = ITEMS.register("cultist_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.CULTIST,
                    0x2B0D38, // Morado oscuro abisal
                    0xA31828, // Carmesí hereje
                    new Item.Properties()));

    // Huevo generador de Pelotita
    public static final DeferredItem<Item> PELOTITA_SPAWN_EGG = ITEMS.register("pelotita_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.PELOTITA,
                    0xFF9EC7, // Rosa pastel
                    0xFFFFFF, // Blanco
                    new Item.Properties()));

    // Huevo generador de Nacido del Vacío (Voidborn)
    public static final DeferredItem<Item> VOIDBORN_SPAWN_EGG = ITEMS.register("voidborn_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.VOIDBORN,
                    0x150B24, // Púrpura oscuro abisal / Vacío
                    0xEDE7E3, // Blanco máscara ósea Hollow
                    new Item.Properties()));

    // Huevo generador de Voidborn Executor (Rango HAZARD con Espada Espiritual)
    public static final DeferredItem<Item> VOIDBORN_EXECUTOR_SPAWN_EGG = ITEMS.register("voidborn_executor_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.VOIDBORN_EXECUTOR,
                    0x2A0B3D, // Púrpura abisal real
                    0xFFB300, // Dorado Hazard brillante
                    new Item.Properties()));

    // Huevo generador de Hornless Voidborn
    public static final DeferredItem<Item> HORNLESS_VOIDBORN_SPAWN_EGG = ITEMS.register("hornless_voidborn_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.HORNLESS_VOIDBORN,
                    0x1E1230, // Púrpura abisal
                    0xE5DFD5, // Blanco hueso
                    new Item.Properties()));

    // Huevo generador de Horned Voidborn
    public static final DeferredItem<Item> HORNED_VOIDBORN_SPAWN_EGG = ITEMS.register("horned_voidborn_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.HORNED_VOIDBORN,
                    0x291038, // Púrpura oscuro
                    0xC92A2A, // Carmesí cuernos
                    new Item.Properties()));

    // Huevo generador de Colossal Voidborn
    public static final DeferredItem<Item> COLOSSAL_VOIDBORN_SPAWN_EGG = ITEMS.register("colossal_voidborn_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.COLOSSAL_VOIDBORN,
                    0x11071C, // Negro abisal
                    0x9C36B5, // Violeta espiritual
                    new Item.Properties()));

    // Huevo generador de Starry (Compañero zorro místico)
    public static final DeferredItem<Item> STARRY_SPAWN_EGG = ITEMS.register("starry_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.STARRY,
                    0xFFA6D5, // Rosa pastel floreciente
                    0x7EE8FA, // Celeste estelar celestial
                    new Item.Properties()));

    // Huevo generador de Brambi (Compañero venado espiritual de la naturaleza)
    public static final DeferredItem<Item> BRAMBI_SPAWN_EGG = ITEMS.register("brambi_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.BRAMBI,
                    0x935B37, // Marrón ciervo bosque
                    0x55A065, // Verde flora viva
                    new Item.Properties()));

    // Huevo generador de Chubby (Compañero nubecita de tormenta)
    public static final DeferredItem<Item> CHUBBY_SPAWN_EGG = ITEMS.register("chubby_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.CHUBBY,
                    0xCFE6F8, // Blanco nube celeste
                    0xFAD02C, // Amarillo relámpago
                    new Item.Properties()));

    // Huevo generador de Cinnamoroll (Cachorrito blanco de las nubes)
    public static final DeferredItem<Item> CINNAMOROLL_SPAWN_EGG = ITEMS.register("cinnamoroll_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.CINNAMOROLL,
                    0xFFFFFF, // Blanco nube suave
                    0x89CFF0, // Celeste pastel Cinnamoroll
                    new Item.Properties()));

    // Huevo generador de Voidborn Leech (Voidborn inicial de entrenamiento)
    public static final DeferredItem<Item> VOIDBORN_LEECH_SPAWN_EGG = ITEMS.register("voidborn_leech_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.VOIDBORN_LEECH,
                    0x1A1025, // Caparazón oscuro del Vacío
                    0xA855F7, // Violeta abisal suave
                    new Item.Properties()));

    // Huevo generador de Voidborn Stalker (Acechador nocturno del Vacío)
    public static final DeferredItem<Item> VOIDBORN_STALKER_SPAWN_EGG = ITEMS.register("voidborn_stalker_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.VOIDBORN_STALKER,
                    0x0B0812, // Negro abisal profundo
                    0x6D28D9, // Violeta espectral
                    new Item.Properties()));

    // Huevo generador de Redfox (Aventurera Kitsune errante)
    public static final DeferredItem<Item> REDFOX_SPAWN_EGG = ITEMS.register("redfox_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.REDFOX,
                    0xD94F04, // Naranja zorro fuego
                    0xFFF2E6, // Blanco nieve
                    new Item.Properties()));

    // Grimorio del Segador Espiritual (Libro de Hechizos Oficial de Iron's Spells - 3 ranuras rápidas)
    public static final DeferredItem<Item> SPIRITUAL_SPELLBOOK = ITEMS.register("spiritual_spellbook",
            () -> new io.redspace.ironsspellbooks.item.SpellBook(3, new Item.Properties().rarity(Rarity.RARE).stacksTo(1))
                    .withAttribute(com.pablo.tenseicraft.magic.spiritual.SpiritualAttributes.SPIRITUAL_SPELL_POWER, 0.15)
                    .withAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MAX_MANA, 100.0)
                    .withAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.COOLDOWN_REDUCTION, 0.10));

    // Botella de Gran Experiencia (10x Experiencia de la botella común)
    public static final DeferredItem<Item> HIGH_EXPERIENCE_BOTTLE = ITEMS.register("high_experience_bottle",
            () -> new HighExperienceBottleItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    // Cristales de Alma (Solidificación anímica para reforjas y armería humana)
    public static final DeferredItem<Item> LESSER_SOUL_FRAGMENT = ITEMS.register("lesser_soul_fragment",
            () -> new SoulCrystalItem(SoulCrystalItem.Tier.LESSER));

    public static final DeferredItem<Item> RESONANT_SOUL_CRYSTAL = ITEMS.register("resonant_soul_crystal",
            () -> new SoulCrystalItem(SoulCrystalItem.Tier.RESONANT));

    public static final DeferredItem<Item> RADIANT_SOUL_GEM = ITEMS.register("radiant_soul_gem",
            () -> new SoulCrystalItem(SoulCrystalItem.Tier.RADIANT));

    public static final DeferredItem<Item> PRIMORDIAL_SOUL_CORE = ITEMS.register("primordial_soul_core",
            () -> new SoulCrystalItem(SoulCrystalItem.Tier.PRIMORDIAL));

    // Voidsteel: Mineral exclusivo del Abismo (Violeta fluorescente)
    public static final DeferredItem<Item> RAW_VOIDSTEEL = ITEMS.register("raw_voidsteel",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<Item> VOIDSTEEL_INGOT = ITEMS.register("voidsteel_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));

    // Semillas de Vida (Dropeadas por Espíritus Protectores al reunir Energía Vital)
    public static final DeferredItem<Item> LIFE_SEEDS = ITEMS.register("life_seeds",
            () -> new LifeSeedsItem(com.pablo.tenseicraft.init.ModBlocks.LIFE_FLOWER_CROP.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    // Pétalos Arcoíris (Cosechados al cultivar la Flor de la Vida madura)
    public static final DeferredItem<Item> RAINBOW_PETALS = ITEMS.register("rainbow_petals",
            () -> new RainbowPetalsItem(new Item.Properties().rarity(Rarity.EPIC)));

    // Frasco de Experiencia RPG Universal (equivale a derrotar una amenaza de rango superior al tuyo)
    public static final DeferredItem<Item> RPG_EXPERIENCE_BOTTLE = ITEMS.register("rpg_experience_bottle",
            () -> new RpgExperienceBottleItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    // Sistema de Pociones Prismáticas (envase cristalino distinto, vuelve a frasco común tras consumirse)
    public static final DeferredItem<Item> PRISMATIC_POTION = ITEMS.register("prismatic_potion",
            () -> new PrismaticPotionItem(PrismaticPotionItem.PrismaticType.BASE,
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> PRISMATIC_STRENGTH_POTION = ITEMS.register("prismatic_strength_potion",
            () -> new PrismaticPotionItem(PrismaticPotionItem.PrismaticType.STRENGTH,
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> PRISMATIC_SWIFTNESS_POTION = ITEMS.register("prismatic_swiftness_potion",
            () -> new PrismaticPotionItem(PrismaticPotionItem.PrismaticType.SWIFTNESS,
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> PRISMATIC_HEALING_POTION = ITEMS.register("prismatic_healing_potion",
            () -> new PrismaticPotionItem(PrismaticPotionItem.PrismaticType.HEALING,
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Huevo generador de Megu (Artesana y Herrera de Reforjas)
    public static final DeferredItem<Item> MEGU_SPAWN_EGG = ITEMS.register("megu_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.MEGU,
                    0x2B2321, // Marrón carbón oscuro
                    0x55C271, // Verde jade
                    new Item.Properties()));

    // Grimorio Personal de los Hechiceros de la Corte (estilo Black Clover)
    public static final DeferredItem<Item> COURT_GRIMOIRE = ITEMS.register("court_grimoire",
            CourtGrimoireItem::new);

    // Huevo generador del Hechicero Anciano (Torre de los Grimorios)
    public static final DeferredItem<Item> ELDER_WIZARD_SPAWN_EGG = ITEMS.register("elder_wizard_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.ELDER_WIZARD,
                    0x2E1A47, // Púrpura arcano
                    0xF4D03F, // Dorado runa
                    new Item.Properties()));

    // Manto de Caballero Mágico (estilo Toros Negros)
    public static final DeferredItem<Item> MAGIC_KNIGHT_MANTLE = ITEMS.register("magic_knight_mantle",
            MagicKnightMantleItem::new);

    public static final DeferredItem<Item> COURT_MAGE_SPAWN_EGG = ITEMS.register("court_mage_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.COURT_MAGE,
                    0x1E3A8A,
                    0x60A5FA,
                    new Item.Properties()));

    public static final DeferredItem<Item> SPIRITUAL_REAPER_SPAWN_EGG = ITEMS.register("spiritual_reaper_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.SPIRITUAL_REAPER,
                    0x2D1B4E,
                    0xA855F7,
                    new Item.Properties()));

    public static final DeferredItem<Item> OUTLAW_SPAWN_EGG = ITEMS.register("outlaw_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.OUTLAW,
                    0x1C1917,
                    0xDC2626,
                    new Item.Properties()));

    // Tenc: Moneda oficial azul de TenseiCraft
    public static final DeferredItem<Item> TENC = ITEMS.register("tenc", TencItem::new);

    // Tenc Real: Moneda dorada equivalente a 1,000 Tencs comunes
    public static final DeferredItem<Item> ROYAL_TENC = ITEMS.register("royal_tenc", RoyalTencItem::new);

    // Joyas y Accesorios Arcanos (vendidos por los Magos de la Corte - ranuras Curios ring / necklace)
    public static final DeferredItem<Item> MANA_CRYSTAL_RING = ITEMS.register("mana_crystal_ring",
            () -> new ArcaneJewelryItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON),
                    60.0D, 0.05D, 0.0D, "item.tenseicraft.mana_crystal_ring.lore", false));

    public static final DeferredItem<Item> COURT_ARCANE_RING = ITEMS.register("court_arcane_ring",
            () -> new ArcaneJewelryItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE),
                    140.0D, 0.12D, 0.0D, "item.tenseicraft.court_arcane_ring.lore", true));

    public static final DeferredItem<Item> MANA_FOCUS_PENDANT = ITEMS.register("mana_focus_pendant",
            () -> new ArcaneJewelryItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE),
                    100.0D, 0.08D, 0.0D, "item.tenseicraft.mana_focus_pendant.lore", false));

    public static final DeferredItem<Item> ARCHMAGE_AMETHYST_AMULET = ITEMS.register("archmage_amethyst_amulet",
            () -> new ArcaneJewelryItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC),
                    250.0D, 0.18D, 0.08D, "item.tenseicraft.archmage_amethyst_amulet.lore", true));

    // Huevo generador de El Verdadero Héroe Leo
    public static final DeferredItem<Item> TRUE_HERO_LEO_SPAWN_EGG = ITEMS.register("true_hero_leo_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.TRUE_HERO_LEO,
                    0x1A0F12,
                    0xF5B82E,
                    new Item.Properties()));

    // Medallas Jerárquicas del Gremio de Aventureros (Carbón -> Netherita, ranura Curios 'charm')
    public static final DeferredItem<Item> COAL_GUILD_MEDAL = ITEMS.register("coal_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.COAL));
    public static final DeferredItem<Item> COPPER_GUILD_MEDAL = ITEMS.register("copper_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.COPPER));
    public static final DeferredItem<Item> IRON_GUILD_MEDAL = ITEMS.register("iron_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.IRON));
    public static final DeferredItem<Item> GOLD_GUILD_MEDAL = ITEMS.register("gold_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.GOLD));
    public static final DeferredItem<Item> EMERALD_GUILD_MEDAL = ITEMS.register("emerald_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.EMERALD));
    public static final DeferredItem<Item> DIAMOND_GUILD_MEDAL = ITEMS.register("diamond_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.DIAMOND));
    public static final DeferredItem<Item> NETHERITE_GUILD_MEDAL = ITEMS.register("netherite_guild_medal",
            () -> new GuildMedalItem(GuildMedalItem.MedalTier.NETHERITE));

    // Huevo generador del Viajero de Mundos (???)
    public static final DeferredItem<Item> WORLD_TRAVELER_SPAWN_EGG = ITEMS.register("world_traveler_spawn_egg",
            () -> new DeferredSpawnEggItem(
                    ModEntities.WORLD_TRAVELER,
                    0x182538,
                    0x55DDFF,
                    new Item.Properties()));
}
