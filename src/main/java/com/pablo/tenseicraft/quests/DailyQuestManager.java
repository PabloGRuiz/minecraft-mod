package com.pablo.tenseicraft.quests;

import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.FactionType;
import com.pablo.tenseicraft.data.ThreatLevel;
import com.pablo.tenseicraft.items.ModItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Genera el tablón rotativo de contratos del Gremio de Aventureros.
 * Ya no existen misiones diarias: todos los contratos del tablón duran 1 hora de la vida real
 * y se reinician automáticamente si el jugador completa los 5 contratos del ciclo actual.
 */
public class DailyQuestManager {

    public static final long CONTRACT_DURATION_MS = 3_600_000L; // 1 hora real

    public static List<Quest> getDailyQuests(Level level, AdventurerRank rank) {
        long fallbackCycle = Math.max(1L, System.currentTimeMillis() / CONTRACT_DURATION_MS);
        return getHourlyGuildQuests(fallbackCycle, rank);
    }

    public static List<Quest> getHourlyGuildQuests(PlayerQuestData questData, AdventurerRank rank) {
        long cycle = (questData != null && questData.getGuildBoardCycle() > 0L)
                ? questData.getGuildBoardCycle()
                : Math.max(1L, System.currentTimeMillis() / CONTRACT_DURATION_MS);
        return getHourlyGuildQuests(cycle, rank);
    }

    public static List<String> getCycleQuestIds(long cycle) {
        return List.of(
                "guild_hunt_" + cycle,
                "guild_soul_" + cycle,
                "guild_supply_" + cycle,
                "guild_bandit_" + cycle,
                "guild_patrol_" + cycle
        );
    }

    public static boolean isTimedGuildContractId(String questId) {
        if (questId == null) return false;
        return questId.startsWith("guild_hunt_")
                || questId.startsWith("guild_soul_")
                || questId.startsWith("guild_supply_")
                || questId.startsWith("guild_bandit_")
                || questId.startsWith("guild_patrol_")
                || questId.startsWith("daily_");
    }

    /**
     * Genera los 5 contratos rotativos del Gremio para el ciclo horario y Rango de Poder dado.
     */
    public static List<Quest> getHourlyGuildQuests(long cycle, AdventurerRank rank) {
        AdventurerRank safeRank = (rank != null) ? rank : AdventurerRank.F;
        List<Quest> contracts = new ArrayList<>();

        contracts.add(generateHuntContract(cycle, safeRank));
        contracts.add(generateSoulContract(cycle, safeRank));
        contracts.add(generateSupplyContract(cycle, safeRank));
        contracts.add(generateBanditContract(cycle, safeRank));
        contracts.add(generatePatrolContract(cycle, safeRank));

        for (Quest q : contracts) {
            QuestRegistry.register(q);
        }

        return contracts;
    }

    private static Quest makeGuildContract(String id, String titleKey, String descKey, AdventurerRank rank,
                                           QuestType type, int targetCount, int targetRankIndex, int rewardXp,
                                           net.minecraft.world.item.Item rewardItem, int rewardItemCount,
                                           int rewardRep, net.minecraft.world.item.Item requiredItem) {
        return new Quest(
                id, titleKey, descKey, null, rank, type, targetCount, targetRankIndex,
                rewardXp, rewardItem, rewardItemCount, rewardRep, requiredItem,
                false, false, null, FactionType.ADVENTURERS_GUILD, Math.max(10, rewardRep), null, false
        );
    }

    private static Quest generateHuntContract(long cycle, AdventurerRank rank) {
        String id = "guild_hunt_" + cycle;
        return switch (rank) {
            case F -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_f.title", "tenseicraft.quest.daily_hunt_f.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 6, ThreatLevel.F.ordinal(), 250, ModItems.TENC.get(), 15, 15, null);
            case E -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_e.title", "tenseicraft.quest.daily_hunt_e.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 5, ThreatLevel.E.ordinal(), 450, ModItems.TENC.get(), 30, 20, null);
            case D -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_d.title", "tenseicraft.quest.daily_hunt_d.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 5, ThreatLevel.D.ordinal(), 750, ModItems.TENC.get(), 60, 25, null);
            case C -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_c.title", "tenseicraft.quest.daily_hunt_c.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 4, ThreatLevel.C.ordinal(), 1300, ModItems.TENC.get(), 120, 30, null);
            case B -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_b.title", "tenseicraft.quest.daily_hunt_b.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 3, ThreatLevel.B.ordinal(), 2200, ModItems.TENC.get(), 250, 40, null);
            case A -> makeGuildContract(id, "tenseicraft.quest.daily_hunt_a.title", "tenseicraft.quest.daily_hunt_a.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 2, ThreatLevel.A.ordinal(), 3800, ModItems.TENC.get(), 500, 50, null);
        };
    }

    private static Quest generateSoulContract(long cycle, AdventurerRank rank) {
        String id = "guild_soul_" + cycle;
        if (rank.getIndex() >= AdventurerRank.B.getIndex()) {
            return makeGuildContract(id, "tenseicraft.quest.daily_soul_high.title", "tenseicraft.quest.daily_soul_high.desc",
                    rank, QuestType.COLLECT_ITEMS, 1, 0, 2800, ModItems.TENC.get(), 350, 45, ModItems.RADIANT_SOUL_GEM.get());
        } else if (rank.getIndex() >= AdventurerRank.D.getIndex()) {
            return makeGuildContract(id, "tenseicraft.quest.daily_soul_mid.title", "tenseicraft.quest.daily_soul_mid.desc",
                    rank, QuestType.COLLECT_ITEMS, 2, 0, 1100, ModItems.TENC.get(), 120, 30, ModItems.RESONANT_SOUL_CRYSTAL.get());
        } else {
            return makeGuildContract(id, "tenseicraft.quest.daily_soul_low.title", "tenseicraft.quest.daily_soul_low.desc",
                    rank, QuestType.COLLECT_ITEMS, 4, 0, 400, ModItems.TENC.get(), 45, 20, ModItems.LESSER_SOUL_FRAGMENT.get());
        }
    }

    private static Quest generateSupplyContract(long cycle, AdventurerRank rank) {
        String id = "guild_supply_" + cycle;
        int variant = (int) (Math.abs(cycle * 7 + rank.getIndex()) % 3);

        if (rank.getIndex() >= AdventurerRank.C.getIndex()) {
            if (variant == 0) {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_gold.title", "tenseicraft.quest.daily_supply_gold.desc",
                        rank, QuestType.COLLECT_ITEMS, 6, 0, 800, ModItems.TENC.get(), 90, 25, Items.GOLD_INGOT);
            } else if (variant == 1) {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_diamond.title", "tenseicraft.quest.daily_supply_diamond.desc",
                        rank, QuestType.COLLECT_ITEMS, 2, 0, 1600, ModItems.TENC.get(), 180, 35, Items.DIAMOND);
            } else {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_lapis.title", "tenseicraft.quest.daily_supply_lapis.desc",
                        rank, QuestType.COLLECT_ITEMS, 16, 0, 900, ModItems.TENC.get(), 85, 25, Items.LAPIS_LAZULI);
            }
        } else {
            if (variant == 0) {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_iron.title", "tenseicraft.quest.daily_supply_iron.desc",
                        rank, QuestType.COLLECT_ITEMS, 8, 0, 350, ModItems.TENC.get(), 30, 15, Items.IRON_INGOT);
            } else if (variant == 1) {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_leather.title", "tenseicraft.quest.daily_supply_leather.desc",
                        rank, QuestType.COLLECT_ITEMS, 6, 0, 300, ModItems.TENC.get(), 25, 15, Items.LEATHER);
            } else {
                return makeGuildContract(id, "tenseicraft.quest.daily_supply_arrows.title", "tenseicraft.quest.daily_supply_arrows.desc",
                        rank, QuestType.COLLECT_ITEMS, 16, 0, 320, ModItems.TENC.get(), 25, 15, Items.ARROW);
            }
        }
    }

    private static Quest generateBanditContract(long cycle, AdventurerRank rank) {
        String id = "guild_bandit_" + cycle;
        return makeGuildContract(id, "tenseicraft.quest.daily_bandit.title", "tenseicraft.quest.daily_bandit.desc",
                rank, QuestType.KILL_SPECIFIC_MOB, 3, 0, 650, ModItems.TENC.get(), 75, 25, null);
    }

    private static Quest generatePatrolContract(long cycle, AdventurerRank rank) {
        String id = "guild_patrol_" + cycle;
        return makeGuildContract(id, "tenseicraft.quest.daily_patrol.title", "tenseicraft.quest.daily_patrol.desc",
                rank, QuestType.PATROL_VILLAGE, 4, 0, 550, ModItems.TENC.get(), 65, 20, null);
    }
}
