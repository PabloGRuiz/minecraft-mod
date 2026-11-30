package com.pablo.tenseicraft.quests;

import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.ThreatLevel;
import com.pablo.tenseicraft.items.ModItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class DailyQuestManager {

    /**
     * Obtiene o genera el tablón de 5 misiones diarias para el día actual y rango del jugador.
     */
    public static List<Quest> getDailyQuests(Level level, AdventurerRank rank) {
        long day = (level != null) ? level.getDayTime() / 24000L : 0L;
        List<Quest> dailies = new ArrayList<>();

        // 1. Cacería de Amenaza según Rango
        dailies.add(generateDailyHuntQuest(day, rank));

        // 2. Recolección de Cristales de Alma para la Forja Humana
        dailies.add(generateDailySoulQuest(day, rank));

        // 3. Suministros y Recursos para la Armería
        dailies.add(generateDailySupplyQuest(day, rank));

        // 4. Contrato de Caza de Bandidos
        dailies.add(generateDailyBanditQuest(day, rank));

        // 5. Patrulla y Protección de Aldeas / Asentamientos
        dailies.add(generateDailyPatrolQuest(day, rank));

        // Registrar todas en el QuestRegistry para que sean accesibles por ID
        for (Quest q : dailies) {
            QuestRegistry.register(q);
        }

        return dailies;
    }

    private static Quest generateDailyHuntQuest(long day, AdventurerRank rank) {
        String id = "daily_hunt_" + day;
        return switch (rank) {
            case F -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_f.title",
                    "tenseicraft.quest.daily_hunt_f.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 6, ThreatLevel.F.ordinal(),
                    250, Items.IRON_INGOT, 4, 15, null, true);
            case E -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_e.title",
                    "tenseicraft.quest.daily_hunt_e.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 5, ThreatLevel.E.ordinal(),
                    450, Items.IRON_INGOT, 6, 20, null, true);
            case D -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_d.title",
                    "tenseicraft.quest.daily_hunt_d.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 5, ThreatLevel.D.ordinal(),
                    750, Items.GOLD_INGOT, 4, 25, null, true);
            case C -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_c.title",
                    "tenseicraft.quest.daily_hunt_c.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 4, ThreatLevel.C.ordinal(),
                    1300, Items.GOLD_INGOT, 8, 30, null, true);
            case B -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_b.title",
                    "tenseicraft.quest.daily_hunt_b.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 3, ThreatLevel.B.ordinal(),
                    2200, Items.DIAMOND, 2, 40, null, true);
            case A -> new Quest(id,
                    "tenseicraft.quest.daily_hunt_a.title",
                    "tenseicraft.quest.daily_hunt_a.desc",
                    rank, QuestType.KILL_MOBS_BY_RANK, 2, ThreatLevel.A.ordinal(),
                    3800, Items.DIAMOND, 4, 50, null, true);
        };
    }

    private static Quest generateDailySoulQuest(long day, AdventurerRank rank) {
        String id = "daily_soul_" + day;
        if (rank.getIndex() >= AdventurerRank.B.getIndex()) {
            return new Quest(id,
                    "tenseicraft.quest.daily_soul_high.title",
                    "tenseicraft.quest.daily_soul_high.desc",
                    rank, QuestType.COLLECT_ITEMS, 1, 0,
                    2800, ModItems.TENC.get(), 12, 45, ModItems.RADIANT_SOUL_GEM.get(), true);
        } else if (rank.getIndex() >= AdventurerRank.D.getIndex()) {
            return new Quest(id,
                    "tenseicraft.quest.daily_soul_mid.title",
                    "tenseicraft.quest.daily_soul_mid.desc",
                    rank, QuestType.COLLECT_ITEMS, 2, 0,
                    1100, ModItems.TENC.get(), 6, 30, ModItems.RESONANT_SOUL_CRYSTAL.get(), true);
        } else {
            return new Quest(id,
                    "tenseicraft.quest.daily_soul_low.title",
                    "tenseicraft.quest.daily_soul_low.desc",
                    rank, QuestType.COLLECT_ITEMS, 4, 0,
                    400, ModItems.TENC.get(), 4, 20, ModItems.LESSER_SOUL_FRAGMENT.get(), true);
        }
    }

    private static Quest generateDailySupplyQuest(long day, AdventurerRank rank) {
        String id = "daily_supply_" + day;
        int variant = (int) (Math.abs(day * 7 + rank.getIndex()) % 3);

        if (rank.getIndex() >= AdventurerRank.C.getIndex()) {
            if (variant == 0) {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_gold.title",
                        "tenseicraft.quest.daily_supply_gold.desc",
                        rank, QuestType.COLLECT_ITEMS, 6, 0,
                        800, ModItems.TENC.get(), 6, 25, Items.GOLD_INGOT, true);
            } else if (variant == 1) {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_diamond.title",
                        "tenseicraft.quest.daily_supply_diamond.desc",
                        rank, QuestType.COLLECT_ITEMS, 2, 0,
                        1600, ModItems.TENC.get(), 10, 35, Items.DIAMOND, true);
            } else {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_lapis.title",
                        "tenseicraft.quest.daily_supply_lapis.desc",
                        rank, QuestType.COLLECT_ITEMS, 16, 0,
                        900, Items.EXPERIENCE_BOTTLE, 4, 25, Items.LAPIS_LAZULI, true);
            }
        } else {
            if (variant == 0) {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_iron.title",
                        "tenseicraft.quest.daily_supply_iron.desc",
                        rank, QuestType.COLLECT_ITEMS, 8, 0,
                        350, Items.BREAD, 6, 15, Items.IRON_INGOT, true);
            } else if (variant == 1) {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_leather.title",
                        "tenseicraft.quest.daily_supply_leather.desc",
                        rank, QuestType.COLLECT_ITEMS, 6, 0,
                        300, Items.COOKED_BEEF, 5, 15, Items.LEATHER, true);
            } else {
                return new Quest(id,
                        "tenseicraft.quest.daily_supply_arrows.title",
                        "tenseicraft.quest.daily_supply_arrows.desc",
                        rank, QuestType.COLLECT_ITEMS, 16, 0,
                        320, Items.IRON_INGOT, 3, 15, Items.ARROW, true);
            }
        }
    }

    private static Quest generateDailyBanditQuest(long day, AdventurerRank rank) {
        String id = "daily_bandit_" + day;
        return new Quest(id,
                "tenseicraft.quest.daily_bandit.title",
                "tenseicraft.quest.daily_bandit.desc",
                rank, QuestType.KILL_SPECIFIC_MOB, 3, 0,
                650, Items.IRON_INGOT, 5, 25, null, true);
    }

    private static Quest generateDailyPatrolQuest(long day, AdventurerRank rank) {
        String id = "daily_patrol_" + day;
        return new Quest(id,
                "tenseicraft.quest.daily_patrol.title",
                "tenseicraft.quest.daily_patrol.desc",
                rank, QuestType.PATROL_VILLAGE, 4, 0,
                550, Items.COOKED_BEEF, 4, 20, null, true);
    }
}
