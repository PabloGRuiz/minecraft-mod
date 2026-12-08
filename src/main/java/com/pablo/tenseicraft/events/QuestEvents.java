package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.data.ThreatLevel;
import com.pablo.tenseicraft.mobs.BossScalingHandler;
import com.pablo.tenseicraft.network.ModNetworking;
import com.pablo.tenseicraft.quests.*;
import com.pablo.tenseicraft.world.dimension.ModDimensions;
import com.pablo.tenseicraft.world.kingdom.KingdomVillageManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;

@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class QuestEvents {

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            initPlayerDailyQuests(player);
            syncMainQuests(player, true);
            ModNetworking.syncQuestsToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            initPlayerDailyQuests(player);
            syncMainQuests(player, true);
            ModNetworking.syncQuestsToPlayer(player);
        }
    }

    private static void initPlayerDailyQuests(ServerPlayer player) {
        PlayerQuestData questData = player.getData(ModAttachments.PLAYER_QUEST_DATA);
        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (questData != null && player.level() != null) {
            questData.checkGuildBoardExpiry(System.currentTimeMillis());
            AdventurerRank rank = (rpgData != null && rpgData.isGuildRegistered()) ? rpgData.getRank() : AdventurerRank.F;
            DailyQuestManager.getHourlyGuildQuests(questData, rank);
        }
    }

    public static void syncMainQuests(ServerPlayer player, boolean notifyNewChapter) {
        if (player == null) return;
        PlayerQuestData questData = player.getData(ModAttachments.PLAYER_QUEST_DATA);
        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (questData == null || rpgData == null) return;

        var mainQuests = QuestRegistry.getMainQuests();
        boolean changed = false;
        boolean shouldNotify = notifyNewChapter;

        for (int pass = 0; pass < mainQuests.size(); pass++) {
            boolean chained = false;
            for (Quest q : mainQuests) {
                if (questData.isQuestClaimed(q.id())) {
                    continue;
                }
                String prereq = q.prerequisiteId();
                if (prereq != null && !questData.isQuestClaimed(prereq)) {
                    break;
                }
                if (!isMainQuestUnlocked(rpgData, q.id())) {
                    break;
                }

                if (!questData.isQuestActive(q.id())) {
                    questData.acceptQuest(q.id());
                    changed = true;
                    if (shouldNotify) {
                        player.sendSystemMessage(Component.translatable("tenseicraft.quest.new_main.title", q.getTitle()));
                        player.sendSystemMessage(Component.translatable("tenseicraft.quest.new_main.objective", q.getObjective()));
                        ModNetworking.sendQuestToast(player, resolveToastTitleKey(q), "tenseicraft.quest.objective_toast", false);
                    }
                }

                int target = Math.max(1, q.targetCount());
                int computed = Math.min(target, computeMainQuestProgress(rpgData, q.id()));
                int previous = questData.getProgress(q.id());

                if (computed >= target) {
                    if (questData.completeMainQuestAuto(q.id(), player)) {
                        changed = true;
                        shouldNotify = true;
                        chained = true;
                    }
                } else if (computed > previous) {
                    questData.setProgress(q.id(), computed);
                    changed = true;
                    ModNetworking.sendQuestToast(player, resolveToastTitleKey(q), computed + "/" + target, false);
                }
                break;
            }
            if (!chained) {
                break;
            }
        }

        if (changed) {
            ModNetworking.syncQuestsToPlayer(player);
        }
    }

    private static boolean isMainQuestUnlocked(PlayerRpgData rpgData, String questId) {
        return switch (questId) {
            case "main_01_traveler" -> true;
            case "main_02_guild" -> true;
            case "main_03_first_blood" -> true;
            case "main_04_ascend_e" -> rpgData.hasDivineBlessingUnlocked();
            case "main_05_ascend_d" -> rpgData.hasDivineBlessingUnlocked();
            default -> true;
        };
    }

    private static int computeMainQuestProgress(PlayerRpgData rpgData, String questId) {
        return switch (questId) {
            case "main_01_traveler" -> rpgData.hasMetWorldTraveler() ? 1 : 0;
            case "main_02_guild" -> rpgData.isGuildRegistered() ? 1 : 0;
            case "main_03_first_blood" -> rpgData.hasKilledFirstMonster() ? 1 : 0;
            case "main_04_ascend_e" -> rpgData.getRank().getIndex() >= AdventurerRank.E.getIndex() ? 1 : 0;
            case "main_05_ascend_d" -> rpgData.getRank().getIndex() >= AdventurerRank.D.getIndex() ? 1 : 0;
            default -> 0;
        };
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Sincronizar misiones principales cada 40 ticks (2 segundos)
            if ((player.tickCount + player.getId()) % 40 == 0) {
                syncMainQuests(player, true);
            }
            // Escalonar el brillo guía sobre el destinatario de cartas activas cada 20 ticks (1 segundo)
            if ((player.tickCount + player.getId()) % 20 == 0) {
                LetterDeliveryManager.tickRecipientBeacon(player);
            }
            // Escalonar la verificación de ubicación y expiración horaria del tablón del Gremio cada 60 ticks (3 segundos)
            if ((player.tickCount + player.getId()) % 60 == 0) {
                KingdomVillageManager.checkPlayerLocation(player);
                PlayerQuestData questData = player.getData(ModAttachments.PLAYER_QUEST_DATA);
                if (questData != null && player.level() != null) {
                    if (questData.checkGuildBoardExpiry(System.currentTimeMillis())) {
                        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
                        AdventurerRank rank = (rpgData != null && rpgData.isGuildRegistered()) ? rpgData.getRank() : AdventurerRank.F;
                        DailyQuestManager.getHourlyGuildQuests(questData, rank);
                        ModNetworking.syncQuestsToPlayer(player);
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND) {
            if (LetterDeliveryManager.handleInteractEntity(player, event.getTarget(), player.getMainHandItem())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            LetterDeliveryManager.handleLetterDropped(player, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        LivingEntity victim = event.getEntity();
        ServerPlayer player = null;
        Entity sourceEntity = event.getSource().getEntity();
        if (sourceEntity instanceof ServerPlayer sp) {
            player = sp;
        } else if (victim.getKillCredit() instanceof ServerPlayer sp) {
            player = sp;
        } else if (victim.getLastAttacker() instanceof ServerPlayer sp) {
            player = sp;
        }
        if (player == null) {
            return;
        }

        ThreatLevel threat = ThreatLevel.determineThreatLevel(victim);
        int victimRankIndex = threat.ordinal();
        boolean isEnemy = victim instanceof Enemy || victim instanceof Monster;
        boolean isAnimal = (victim instanceof Animal) && !(victim instanceof Enemy);
        boolean nearSettlement = KingdomVillageManager.isNearSettlement(victim.level(), victim.blockPosition(), 64.0);

        // Las kills del grupo cuentan para todos los miembros en misiones del GREMIO (NO en misiones principales ni de facción)
        java.util.List<ServerPlayer> partyMembers = com.pablo.tenseicraft.party.PartyManager.getOnlinePartyMembers(player);
        for (ServerPlayer member : partyMembers) {
            boolean isDirectKiller = (member == player);
            PlayerQuestData memberQuestData = member.getData(ModAttachments.PLAYER_QUEST_DATA);
            if (memberQuestData == null) continue;
            PlayerRpgData memberRpgData = member.getData(ModAttachments.PLAYER_RPG_DATA);

            if (isDirectKiller) {
                if (victim instanceof com.pablo.tenseicraft.entities.WindMasterBossEntity) {
                    member.getPersistentData().putBoolean("DefeatedWindMasterBoss", true);
                } else if (victim instanceof com.pablo.tenseicraft.entities.UndeadAdventurerBossEntity) {
                    member.getPersistentData().putBoolean("DefeatedUndeadBoss", true);
                } else if (victim instanceof com.pablo.tenseicraft.entities.CultistBossEntity) {
                    member.getPersistentData().putBoolean("RpgKilledCultistBoss", true);
                }
                syncMainQuests(member, true);

                // Auto-sincronizar misión de Alice en PlayerQuestData si se inició en PlayerRpgData
                if (memberRpgData != null && memberRpgData.isAliceQuestActive() && !memberRpgData.isAliceQuestCompleted()) {
                    if (!memberQuestData.isQuestActive("alice_spiritual_trial") && !memberQuestData.isQuestClaimed("alice_spiritual_trial")) {
                        memberQuestData.acceptQuest("alice_spiritual_trial");
                        int currentKills = memberRpgData.getAliceDMonstersKilled();
                        if (currentKills > 0) {
                            memberQuestData.setProgress("alice_spiritual_trial", currentKills);
                        }
                        ModNetworking.syncQuestsToPlayer(member);
                    }
                }
            }

            for (Map.Entry<String, Integer> entry : memberQuestData.getActiveQuests().entrySet()) {
                String questId = entry.getKey();
                Quest quest = QuestRegistry.getQuest(questId);
                if (quest == null || memberQuestData.isCompleted(questId, member)) {
                    continue;
                }

                // Solo se comparten las misiones del Gremio; las Principales y las de Facción son individuales
                boolean isGuildSharedQuest = !quest.isMain()
                        && (quest.faction() == null || quest.faction() == com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD)
                        && !"alice_spiritual_trial".equals(questId)
                        && !"alice_cultist_hunt".equals(questId);
                if (!isDirectKiller && !isGuildSharedQuest) {
                    continue;
                }

                boolean matched = false;

                if (quest.type() == QuestType.KILL_MOBS_BY_RANK && isEnemy) {
                    if (victimRankIndex >= quest.targetRankIndex()) {
                        matched = true;
                    }
                } else if (quest.type() == QuestType.HUNT_ANIMALS && isAnimal) {
                    matched = true;
                } else if (quest.type() == QuestType.PATROL_VILLAGE && isEnemy && nearSettlement) {
                    matched = true;
                } else if (quest.type() == QuestType.KILL_SPECIFIC_MOB) {
                    if ("alice_cultist_hunt".equals(questId) && victim instanceof com.pablo.tenseicraft.entities.CultistBossEntity) {
                        matched = true;
                    } else if ("guild_special_undead_adventurer".equals(questId)
                            && victim instanceof com.pablo.tenseicraft.entities.UndeadAdventurerBossEntity) {
                        matched = true;
                        memberQuestData.clearQuestTargetPos(questId);
                        member.sendSystemMessage(Component.translatable("tenseicraft.quest.undead_boss.defeated_report")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    } else if ((questId.startsWith("daily_bandit_") || questId.startsWith("guild_bandit_"))
                            && (victim instanceof com.pablo.tenseicraft.entities.BanditEntity || victim instanceof AbstractIllager)) {
                        matched = true;
                    }
                } else if (quest.type() == QuestType.KILL_ABYSS_VOIDBORN) {
                    if (ModDimensions.isAbyssRift(victim.level())) {
                        matched = matchesVoidbornTarget(victim, quest.targetMobId());
                    }
                } else if (quest.type() == QuestType.KILL_ISB_BOSS) {
                    matched = matchesIsbBossTarget(victim, quest.targetMobId());
                }

                if (matched) {
                    boolean progressed = memberQuestData.addProgress(questId, 1);
                    if (progressed) {
                        int cur = memberQuestData.getProgress(questId);
                        boolean completed = memberQuestData.isCompleted(questId);
                        ModNetworking.sendQuestToast(member, resolveToastTitleKey(quest), cur + "/" + quest.targetCount(), completed);
                        ModNetworking.syncQuestsToPlayer(member);

                        // Sincronizar específicamente la misión de Alice con PlayerRpgData (solo killer directo)
                        if (isDirectKiller && "alice_spiritual_trial".equals(questId) && memberRpgData != null) {
                            memberRpgData.setAliceDMonstersKilled(cur);
                            member.sendSystemMessage(Component.translatable("tenseicraft.quest.alice_trial.progress", cur));
                            if (completed) {
                                memberRpgData.setAliceQuestCompleted(true);
                                member.sendSystemMessage(Component.empty());
                                member.sendSystemMessage(Component.translatable("tenseicraft.quest.alice_trial.completed_header").withStyle(ChatFormatting.BOLD));
                                member.sendSystemMessage(Component.translatable("tenseicraft.quest.alice_trial.completed_desc"));
                                member.sendSystemMessage(Component.empty());
                                member.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
                            }
                            ModNetworking.syncToPlayer(member);
                        }
                    }
                }
            }
        }
    }

    public static void onAccessoryEvolved(ServerPlayer player) {
        PlayerQuestData questData = player.getData(ModAttachments.PLAYER_QUEST_DATA);
        if (questData == null) return;

        for (Map.Entry<String, Integer> entry : questData.getActiveQuests().entrySet()) {
            String questId = entry.getKey();
            Quest quest = QuestRegistry.getQuest(questId);
            if (quest == null || questData.isCompleted(questId)) continue;

            if (quest.type() == QuestType.EVOLVE_ACCESSORY) {
                boolean progressed = questData.addProgress(questId, 1);
                if (progressed) {
                    int cur = questData.getProgress(questId);
                    boolean completed = questData.isCompleted(questId);
                    ModNetworking.sendQuestToast(player, resolveToastTitleKey(quest), cur + "/" + quest.targetCount(), completed);
                    ModNetworking.syncQuestsToPlayer(player);
                }
            }
        }
    }

    private static String resolveToastTitleKey(Quest quest) {
        String key = quest.titleKey();
        if (key != null && (key.startsWith("tenseicraft.") || key.startsWith("quest."))) {
            return key;
        }
        return key != null ? key : quest.id();
    }

    private static boolean matchesVoidbornTarget(LivingEntity victim, String targetMobId) {
        boolean isAnyVoidborn = victim instanceof com.pablo.tenseicraft.entities.VoidbornEntity
                || victim instanceof com.pablo.tenseicraft.entities.VoidbornLeechEntity
                || victim instanceof com.pablo.tenseicraft.entities.HornlessVoidbornEntity
                || victim instanceof com.pablo.tenseicraft.entities.HornedVoidbornEntity
                || victim instanceof com.pablo.tenseicraft.entities.ColossalVoidbornEntity
                || victim instanceof com.pablo.tenseicraft.entities.VoidbornExecutorEntity;
        if (!isAnyVoidborn) return false;

        if (targetMobId == null || "any_voidborn".equals(targetMobId)) {
            return true;
        }
        if ("elite_voidborn".equals(targetMobId)) {
            if (victim instanceof com.pablo.tenseicraft.entities.HornedVoidbornEntity
                    || victim instanceof com.pablo.tenseicraft.entities.ColossalVoidbornEntity
                    || victim instanceof com.pablo.tenseicraft.entities.VoidbornExecutorEntity) {
                return true;
            }
            if (victim instanceof com.pablo.tenseicraft.entities.VoidbornEntity vb) {
                return vb.isRankA() || vb.isExecutor();
            }
            return false;
        }
        if ("boss_voidborn".equals(targetMobId)) {
            return victim instanceof com.pablo.tenseicraft.entities.ColossalVoidbornEntity
                    || victim instanceof com.pablo.tenseicraft.entities.VoidbornExecutorEntity
                    || (victim instanceof com.pablo.tenseicraft.entities.VoidbornEntity vb && vb.isExecutor());
        }
        return false;
    }

    private static boolean matchesIsbBossTarget(LivingEntity victim, String targetMobId) {
        ResourceLocation loc = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        if (loc == null || !"irons_spellbooks".equals(loc.getNamespace())) {
            return false;
        }
        String path = loc.getPath();
        if (!BossScalingHandler.isIronsSpellbooksBossPath(path)) {
            return false;
        }
        return targetMobId == null || "any_isb_boss".equals(targetMobId) || targetMobId.equals(path);
    }
}
