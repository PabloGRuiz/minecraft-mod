package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.items.GuildMedalItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;

/**
 * Efectos acumulativos de las Medallas Jerárquicas del Gremio (Carbón -> Netherita):
 * 1. Carbón: 20% probabilidad de cocinar carne / fundir minerales al matar o minar.
 * 2. Cobre: Prisa Minera I (Haste I).
 * 3. Hierro: Resistencia I (Resistance I).
 * 4. Oro: Absorción I (Absorption I, renovada periódicamente).
 * 5. Esmeralda: +10 Suerte (aplicado en PlayerRpgData.getCuriosBonus).
 * 6. Diamante: Fuerza II (Strength II).
 * 7. Netherita: +5 en todos los stats excepto Suerte (aplicado en PlayerRpgData.getCuriosBonus).
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class GuildMedalEvents {

    private static final float AUTO_SMELT_CHANCE = 0.22F;

    private static final Map<Item, Item> SMELT_MAP = Map.ofEntries(
            Map.entry(Items.RAW_IRON, Items.IRON_INGOT),
            Map.entry(Items.RAW_COPPER, Items.COPPER_INGOT),
            Map.entry(Items.RAW_GOLD, Items.GOLD_INGOT),
            Map.entry(Items.IRON_ORE, Items.IRON_INGOT),
            Map.entry(Items.DEEPSLATE_IRON_ORE, Items.IRON_INGOT),
            Map.entry(Items.COPPER_ORE, Items.COPPER_INGOT),
            Map.entry(Items.DEEPSLATE_COPPER_ORE, Items.COPPER_INGOT),
            Map.entry(Items.GOLD_ORE, Items.GOLD_INGOT),
            Map.entry(Items.DEEPSLATE_GOLD_ORE, Items.GOLD_INGOT),
            Map.entry(Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP),
            Map.entry(Items.BEEF, Items.COOKED_BEEF),
            Map.entry(Items.PORKCHOP, Items.COOKED_PORKCHOP),
            Map.entry(Items.CHICKEN, Items.COOKED_CHICKEN),
            Map.entry(Items.MUTTON, Items.COOKED_MUTTON),
            Map.entry(Items.RABBIT, Items.COOKED_RABBIT),
            Map.entry(Items.COD, Items.COOKED_COD),
            Map.entry(Items.SALMON, Items.COOKED_SALMON),
            Map.entry(Items.POTATO, Items.BAKED_POTATO)
    );

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if ((player.tickCount + player.getId()) % 40 != 0) return;

        int tier = GuildMedalItem.getEquippedMedalTier(player);
        if (tier <= 0) return;

        // Cobre (2+): Prisa Minera I
        if (tier >= 2) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 100, 0, true, false, true));
        }
        // Hierro (3+): Resistencia I
        if (tier >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, true, false, true));
        }
        // Oro (4+): Absorción I (se refresca cada 30s si expiró para no regalar corazones infinitos cada 2s)
        if (tier >= 4 && !player.hasEffect(MobEffects.ABSORPTION)) {
            long nextAbsTick = player.getPersistentData().getLong("RpgGuildMedalAbsTick");
            long now = player.level().getGameTime();
            if (now >= nextAbsTick) {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0, true, false, true));
                player.getPersistentData().putLong("RpgGuildMedalAbsTick", now + 600L);
            }
        }
        // Diamante (6+): Fuerza II
        if (tier >= 6) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1, true, false, true));
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;

        int tier = GuildMedalItem.getEquippedMedalTier(player);
        if (tier < 1) return;

        boolean smeltedAny = false;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            Item cooked = SMELT_MAP.get(stack.getItem());
            if (cooked != null && player.getRandom().nextFloat() < AUTO_SMELT_CHANCE) {
                drop.setItem(new ItemStack(cooked, stack.getCount()));
                smeltedAny = true;
            }
        }
        if (smeltedAny && event.getEntity().level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, event.getEntity().getX(), event.getEntity().getY() + 0.5D,
                    event.getEntity().getZ(), 8, 0.25D, 0.25D, 0.25D, 0.03D);
        }
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        int tier = GuildMedalItem.getEquippedMedalTier(player);
        if (tier < 1) return;

        boolean smeltedAny = false;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            Item smelted = SMELT_MAP.get(stack.getItem());
            if (smelted != null && player.getRandom().nextFloat() < AUTO_SMELT_CHANCE) {
                drop.setItem(new ItemStack(smelted, stack.getCount()));
                smeltedAny = true;
            }
        }
        if (smeltedAny && event.getLevel() instanceof ServerLevel sl) {
            var pos = event.getPos();
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    6, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }
}
