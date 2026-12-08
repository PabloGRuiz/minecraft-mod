package com.pablo.tenseicraft.magic;

import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.ModItems;
import com.pablo.tenseicraft.items.SpiritualSwordItem;
import com.pablo.tenseicraft.items.SpiritualSwordItem.BladeElement;
import com.pablo.tenseicraft.network.ModNetworking;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainerMutable;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.network.EquipmentChangedPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Enlace central entre los 8 Elementos Espirituales de TenseiCraft y las escuelas / hechizos nativos de
 * Iron's Spells 'n Spellbooks para el Grimorio Personal estilo Black Clover.
 */
public final class GrimoireElementHelper {

    public static final String TAG_GRIMOIRE_OWNER_NAME = "GrimoireOwnerName";
    public static final String TAG_GRIMOIRE_OWNER_UUID = "GrimoireOwnerUUID";
    public static final String TAG_GRIMOIRE_ELEMENT = "GrimoireElement";

    private GrimoireElementHelper() {}

    /**
     * Resuelve el elemento espiritual actual del jugador (desde PlayerRpgData o su Espada Espiritual vinculada).
     */
    public static BladeElement resolvePlayerElement(Player player, PlayerRpgData data) {
        if (data != null) {
            BladeElement stored = BladeElement.byId(data.getSoulBladeElement());
            if (stored != null && stored != BladeElement.NONE) {
                return stored;
            }
        }
        if (player != null) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() instanceof SpiritualSwordItem && SpiritualSwordItem.isSoulBound(stack)) {
                    BladeElement swordElem = SpiritualSwordItem.getBladeElement(stack);
                    if (swordElem != BladeElement.NONE) {
                        if (data != null) {
                            data.setSoulBladeElement(swordElem.getId());
                        }
                        return swordElem;
                    }
                }
            }
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof SpiritualSwordItem && SpiritualSwordItem.isSoulBound(offhand)) {
                BladeElement swordElem = SpiritualSwordItem.getBladeElement(offhand);
                if (swordElem != BladeElement.NONE) {
                    if (data != null) {
                        data.setSoulBladeElement(swordElem.getId());
                    }
                    return swordElem;
                }
            }
        }
        return BladeElement.NONE;
    }

    /**
     * Garantiza que el jugador posea un Elemento Espiritual activo; si aún no despertó su espada,
     * sortea uno de los 8 elementos activos y lo persiste para que su futura espada herede ese mismo elemento.
     */
    public static BladeElement ensurePlayerElement(Player player, PlayerRpgData data) {
        BladeElement existing = resolvePlayerElement(player, data);
        if (existing != BladeElement.NONE) {
            return existing;
        }
        BladeElement[] pool = BladeElement.ACTIVE_ELEMENTS;
        BladeElement rolled = pool[player.getRandom().nextInt(pool.length)];
        if (data != null) {
            data.setSoulBladeElement(rolled.getId());
        }
        return rolled;
    }

    /**
     * Indica si una escuela mágica de Iron's Spells pertenece al elemento espiritual del jugador.
     */
    public static boolean isSchoolAllowed(BladeElement element, SchoolType school) {
        if (element == null || element == BladeElement.NONE || school == null) {
            return false;
        }
        return switch (element) {
            case IGNIS -> school == SchoolRegistry.FIRE.get();
            case FULGUR -> school == SchoolRegistry.LIGHTNING.get();
            case GLACIES -> school == SchoolRegistry.ICE.get();
            case UMBRA -> school == SchoolRegistry.ENDER.get() || school == SchoolRegistry.ELDRITCH.get();
            case LUX -> school == SchoolRegistry.HOLY.get();
            case NATURA -> school == SchoolRegistry.NATURE.get();
            case SANGUIS -> school == SchoolRegistry.BLOOD.get();
            case ARCANA -> school == SchoolRegistry.EVOCATION.get();
            default -> false;
        };
    }

    /**
     * Devuelve el hechizo inicial débil (nivel 1) nativo de Iron's Spells para Rango D según el elemento.
     */
    public static AbstractSpell getStarterSpell(BladeElement element) {
        if (element == null || element == BladeElement.NONE) {
            return SpellRegistry.FIREBOLT_SPELL.get();
        }
        return switch (element) {
            case IGNIS -> SpellRegistry.FIREBOLT_SPELL.get();
            case FULGUR -> SpellRegistry.ELECTROCUTE_SPELL.get();
            case GLACIES -> SpellRegistry.ICICLE_SPELL.get();
            case UMBRA -> SpellRegistry.MAGIC_MISSILE_SPELL.get();
            case LUX -> SpellRegistry.GUIDING_BOLT_SPELL.get();
            case NATURA -> SpellRegistry.POISON_ARROW_SPELL.get();
            case SANGUIS -> SpellRegistry.BLOOD_NEEDLES_SPELL.get();
            case ARCANA -> SpellRegistry.FIRECRACKER_SPELL.get();
            default -> SpellRegistry.FIREBOLT_SPELL.get();
        };
    }

    /**
     * Conjunto de hechizos nativos de nivel intermedio (Rango C) por cada elemento espiritual.
     */
    public static List<AbstractSpell> getRankCSpellPool(BladeElement element) {
        if (element == null || element == BladeElement.NONE) {
            element = BladeElement.IGNIS;
        }
        return switch (element) {
            case IGNIS -> List.of(
                    SpellRegistry.FIRE_ARROW_SPELL.get(),
                    SpellRegistry.BURNING_DASH_SPELL.get(),
                    SpellRegistry.FLAMING_STRIKE_SPELL.get(),
                    SpellRegistry.FIRE_BREATH_SPELL.get()
            );
            case FULGUR -> List.of(
                    SpellRegistry.LIGHTNING_BOLT_SPELL.get(),
                    SpellRegistry.VOLT_STRIKE_SPELL.get(),
                    SpellRegistry.CHARGE_SPELL.get(),
                    SpellRegistry.BALL_LIGHTNING_SPELL.get()
            );
            case GLACIES -> List.of(
                    SpellRegistry.RAY_OF_FROST_SPELL.get(),
                    SpellRegistry.FROST_STEP_SPELL.get(),
                    SpellRegistry.CONE_OF_COLD_SPELL.get(),
                    SpellRegistry.ICE_SPIKES_SPELL.get()
            );
            case UMBRA -> List.of(
                    SpellRegistry.MAGIC_ARROW_SPELL.get(),
                    SpellRegistry.TELEPORT_SPELL.get(),
                    SpellRegistry.SHADOW_SLASH.get(),
                    SpellRegistry.EVASION_SPELL.get()
            );
            case LUX -> List.of(
                    SpellRegistry.HEAL_SPELL.get(),
                    SpellRegistry.FORTIFY_SPELL.get(),
                    SpellRegistry.HASTE_SPELL.get(),
                    SpellRegistry.DIVINE_SMITE_SPELL.get()
            );
            case NATURA -> List.of(
                    SpellRegistry.OAKSKIN_SPELL.get(),
                    SpellRegistry.ROOT_SPELL.get(),
                    SpellRegistry.ACID_ORB_SPELL.get(),
                    SpellRegistry.POISON_SPLASH_SPELL.get()
            );
            case SANGUIS -> List.of(
                    SpellRegistry.BLOOD_SLASH_SPELL.get(),
                    SpellRegistry.BLOOD_STEP_SPELL.get(),
                    SpellRegistry.DEVOUR_SPELL.get(),
                    SpellRegistry.RAY_OF_SIPHONING_SPELL.get()
            );
            case ARCANA -> List.of(
                    SpellRegistry.FANG_STRIKE_SPELL.get(),
                    SpellRegistry.SHIELD_SPELL.get(),
                    SpellRegistry.GUST_SPELL.get(),
                    SpellRegistry.ARROW_VOLLEY_SPELL.get()
            );
            default -> List.of(SpellRegistry.FIRE_ARROW_SPELL.get());
        };
    }

    /**
     * Otorga automáticamente un hechizo adicional del elemento del jugador al alcanzar Rango C (una vez por jugador).
     */
    public static AbstractSpell tryGrantRankCSpell(ServerPlayer player, PlayerRpgData data) {
        if (player == null || data == null) return null;
        if (!data.hasCourtGrimoire() || data.isGrimoireRankCSpellClaimed()) return null;
        if (data.getRank().getIndex() < AdventurerRank.C.getIndex()) return null;

        BladeElement element = ensurePlayerElement(player, data);
        List<AbstractSpell> pool = getRankCSpellPool(element);
        List<AbstractSpell> candidates = new ArrayList<>();
        for (AbstractSpell spell : pool) {
            if (spell != null && !data.getUnlockedGrimoireSpells().containsKey(spell.getSpellId())) {
                candidates.add(spell);
            }
        }
        if (candidates.isEmpty()) {
            candidates.addAll(pool);
        }
        if (candidates.isEmpty()) return null;

        AbstractSpell granted = candidates.get(player.getRandom().nextInt(candidates.size()));
        data.unlockGrimoireSpell(granted.getSpellId(), 1);
        data.setGrimoireRankCSpellClaimed(true);

        if (data.isGrimoireSummoned()) {
            ItemStack rebuilt = buildGrimoireStack(player, data);
            Utils.setPlayerSpellbookStack(player, rebuilt);
            PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
        }
        ModNetworking.syncToPlayer(player);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9F, 1.2F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.1F, 1.15F);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY() + 1.1, player.getZ(), 25, 0.4, 0.5, 0.4, 0.12);
        spawnElementParticles(sl, player.getX(), player.getY() + 1.2, player.getZ(), element);

        Component spellComp = Component.translatable(granted.getComponentId()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
        Component elemComp = Component.translatable(element.getTranslationKey()).withStyle(element.getColor());

        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("tenseicraft.grimoire.rank_c.header"));
        player.sendSystemMessage(Component.translatable("tenseicraft.grimoire.rank_c.unlocked", spellComp, elemComp));
        player.sendSystemMessage(Component.empty());

        return granted;
    }

    /**
     * Indica si un hechizo universal del Grimorio (ej. Zona de Maná) ignora la restricción elemental.
     */
    public static boolean isUniversalGrimoireSpell(AbstractSpell spell) {
        return spell != null && isUniversalGrimoireSpellId(spell.getSpellId());
    }

    public static boolean isUniversalGrimoireSpellId(String spellId) {
        if (spellId == null || spellId.isEmpty()) {
            return false;
        }
        AbstractSpell manaZone = com.pablo.tenseicraft.magic.spiritual.SpiritualSpells.MANA_ZONE.get();
        return manaZone != null && manaZone.getSpellId().equals(spellId);
    }

    /**
     * Enseña al jugador el hechizo único Zona de Maná (Mana Zone) de los Magos de la Corte.
     */
    public static boolean grantManaZone(ServerPlayer player, PlayerRpgData data) {
        if (player == null || data == null || data.hasManaZoneUnlocked()) {
            return false;
        }

        AbstractSpell manaZone = com.pablo.tenseicraft.magic.spiritual.SpiritualSpells.MANA_ZONE.get();
        if (manaZone == null) {
            return false;
        }

        data.setManaZoneUnlocked(true);
        data.unlockGrimoireSpell(manaZone.getSpellId(), 1);

        if (data.isGrimoireSummoned()) {
            ItemStack rebuilt = buildGrimoireStack(player, data);
            Utils.setPlayerSpellbookStack(player, rebuilt);
            PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
        }
        ModNetworking.syncToPlayer(player);

        ServerLevel sl = player.serverLevel();
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.15F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.1F, 1.25F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.1F, 1.15F);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY() + 1.1, player.getZ(), 28, 0.45, 0.6, 0.45, 0.12);
        sl.sendParticles(ParticleTypes.ENCHANT,
                player.getX(), player.getY() + 1.2, player.getZ(), 35, 0.5, 0.6, 0.5, 0.12);
        sl.sendParticles(ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.1, player.getZ(), 18, 0.45, 0.5, 0.45, 0.06);

        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("tenseicraft.elder_wizard.mana_zone.header"));
        player.sendSystemMessage(Component.translatable("tenseicraft.elder_wizard.mana_zone.speech"));
        player.sendSystemMessage(Component.translatable("tenseicraft.elder_wizard.mana_zone.hint"));
        player.sendSystemMessage(Component.empty());

        ModNetworking.sendQuestToast(player, "spell.tenseicraft.mana_zone", "tenseicraft.elder_wizard.mana_zone.toast", true);
        return true;
    }

    /**
     * Cuenta cuántos hechizos válidos para el elemento actual tiene desbloqueados el jugador en su Grimorio.
     */
    public static int countExpectedGrimoireSpells(PlayerRpgData data, BladeElement element) {
        if (data == null) return 0;
        if (data.hasManaZoneUnlocked()) {
            AbstractSpell manaZone = com.pablo.tenseicraft.magic.spiritual.SpiritualSpells.MANA_ZONE.get();
            if (manaZone != null) {
                data.unlockGrimoireSpell(manaZone.getSpellId(), 1);
            }
        }
        AbstractSpell starter = getStarterSpell(element);
        int count = (starter != null) ? 1 : 0;
        for (String id : data.getUnlockedGrimoireSpells().keySet()) {
            AbstractSpell sp = SpellRegistry.getSpell(id);
            if (sp != null && sp != starter && (isSchoolAllowed(element, sp.getSchoolType()) || isUniversalGrimoireSpell(sp))) {
                count++;
                if (count >= 10) break;
            }
        }
        return count;
    }

    /**
     * Construye o reconstruye la instancia de {@link com.pablo.tenseicraft.items.CourtGrimoireItem} del jugador
     * únicamente con su hechizo inicial y los hechizos desbloqueados que coincidan con su elemento actual.
     */
    public static ItemStack buildGrimoireStack(ServerPlayer player, PlayerRpgData data) {
        BladeElement element = ensurePlayerElement(player, data);
        AbstractSpell starter = getStarterSpell(element);
        if (starter != null && data != null) {
            data.unlockGrimoireSpell(starter.getSpellId(), 1);
        }
        if (data != null && data.hasManaZoneUnlocked()) {
            AbstractSpell manaZone = com.pablo.tenseicraft.magic.spiritual.SpiritualSpells.MANA_ZONE.get();
            if (manaZone != null) {
                data.unlockGrimoireSpell(manaZone.getSpellId(), 1);
            }
        }

        // Si ya reclamó el hito de Rango C pero cambió de elemento (ej. reroll), garantizar un hechizo de Rango C del nuevo elemento
        if (data != null && data.isGrimoireRankCSpellClaimed()) {
            boolean hasElementExtra = false;
            for (String id : data.getUnlockedGrimoireSpells().keySet()) {
                AbstractSpell sp = SpellRegistry.getSpell(id);
                if (sp != null && sp != starter && isSchoolAllowed(element, sp.getSchoolType())) {
                    hasElementExtra = true;
                    break;
                }
            }
            if (!hasElementExtra) {
                List<AbstractSpell> pool = getRankCSpellPool(element);
                if (!pool.isEmpty()) {
                    AbstractSpell extra = pool.get(player.getRandom().nextInt(pool.size()));
                    data.unlockGrimoireSpell(extra.getSpellId(), 1);
                }
            }
        }

        ItemStack stack = new ItemStack(ModItems.COURT_GRIMOIRE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_GRIMOIRE_OWNER_NAME, player.getScoreboardName());
        tag.putString(TAG_GRIMOIRE_OWNER_UUID, player.getUUID().toString());
        tag.putString(TAG_GRIMOIRE_ELEMENT, element.getId());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        ISpellContainer container = ISpellContainer.create(10, true, true);
        ISpellContainerMutable mutable = container.mutableCopy();

        int slotIdx = 0;
        if (starter != null) {
            int starterLvl = (data != null) ? data.getUnlockedGrimoireSpells().getOrDefault(starter.getSpellId(), 1) : 1;
            mutable.addSpellAtIndex(starter, Math.max(1, starterLvl), slotIdx++, true);
        }

        if (data != null) {
            for (Map.Entry<String, Integer> entry : data.getUnlockedGrimoireSpells().entrySet()) {
                if (slotIdx >= 10) break;
                AbstractSpell spell = SpellRegistry.getSpell(entry.getKey());
                if (spell == null || spell == starter) continue;
                if (!isSchoolAllowed(element, spell.getSchoolType()) && !isUniversalGrimoireSpell(spell)) continue;
                mutable.addSpellAtIndex(spell, Math.max(1, entry.getValue()), slotIdx++, true);
            }
        }

        ISpellContainer.set(stack, mutable.toImmutable());
        return stack;
    }

    public static void equipPersonalGrimoire(ServerPlayer player, PlayerRpgData data) {
        if (player == null || data == null) return;
        ItemStack built = buildGrimoireStack(player, data);
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
            inv.getStacksHandler("spellbook").ifPresent(handler -> {
                if (handler.getSlots() > 0) {
                    handler.getStacks().setStackInSlot(0, built);
                }
            });
        });
        PacketDistributor.sendToPlayer(player, new EquipmentChangedPacket());
    }

    public static void spawnElementParticles(ServerLevel level, double x, double y, double z, BladeElement element) {
        int rgb = com.pablo.tenseicraft.init.ModParticles.getElementColorRgb(element);
        com.pablo.tenseicraft.network.SpawnLodestoneVfxPayload.send(
                level, com.pablo.tenseicraft.network.SpawnLodestoneVfxPayload.TYPE_VORTEX_SWIRL,
                x, y, z, 0.0, 1.0, 0.0, rgb, 0.65F, 10);
    }
}
