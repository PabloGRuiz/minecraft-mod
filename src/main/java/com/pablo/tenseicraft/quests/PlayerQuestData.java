package com.pablo.tenseicraft.quests;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.*;

public class PlayerQuestData implements INBTSerializable<CompoundTag> {

    public static final int QUESTS_PER_GUILD_RANK_UP = 15;

    private final Map<String, Integer> activeQuests = new LinkedHashMap<>();
    private final Set<String> claimedQuests = new HashSet<>();
    private final Map<String, net.minecraft.core.BlockPos> questTargetPositions = new LinkedHashMap<>();
    private int guildQuestsCompletedInRank = 0;
    private long lastDailyDay = -1;
    private long guildBoardStartMs = 0L;
    private long guildBoardCycle = 0L;
    private String pinnedQuestId = "";

    public PlayerQuestData() {
    }

    public long getLastDailyDay() {
        return lastDailyDay;
    }

    public long getGuildBoardStartMs() {
        return guildBoardStartMs;
    }

    public long getGuildBoardCycle() {
        if (this.guildBoardCycle <= 0L) {
            long now = System.currentTimeMillis();
            this.guildBoardStartMs = now;
            this.guildBoardCycle = Math.max(1L, now / DailyQuestManager.CONTRACT_DURATION_MS);
        }
        return this.guildBoardCycle;
    }

    public long getGuildBoardRemainingMs(long nowMs) {
        if (this.guildBoardStartMs <= 0L) {
            return DailyQuestManager.CONTRACT_DURATION_MS;
        }
        long elapsed = Math.max(0L, nowMs - this.guildBoardStartMs);
        return Math.max(0L, DailyQuestManager.CONTRACT_DURATION_MS - elapsed);
    }

    /**
     * Verifica si pasó 1 hora real desde el inicio del tablón del Gremio actual.
     * Si expiró, limpia los contratos anteriores y rota al siguiente ciclo de 1 hora.
     */
    public boolean checkGuildBoardExpiry(long nowMs) {
        if (this.guildBoardStartMs <= 0L || this.guildBoardCycle <= 0L) {
            this.guildBoardStartMs = nowMs;
            this.guildBoardCycle = Math.max(1L, nowMs / DailyQuestManager.CONTRACT_DURATION_MS);
            return true;
        }
        if (nowMs - this.guildBoardStartMs >= DailyQuestManager.CONTRACT_DURATION_MS) {
            this.activeQuests.keySet().removeIf(DailyQuestManager::isTimedGuildContractId);
            this.claimedQuests.removeIf(DailyQuestManager::isTimedGuildContractId);
            if (DailyQuestManager.isTimedGuildContractId(this.pinnedQuestId)) {
                this.pinnedQuestId = "";
            }
            this.guildBoardCycle++;
            this.guildBoardStartMs = nowMs;
            return true;
        }
        return false;
    }

    public void checkDailyReset(long currentDay) {
        this.lastDailyDay = currentDay;
        checkGuildBoardExpiry(System.currentTimeMillis());
    }

    public String getPinnedQuestId() {
        return pinnedQuestId;
    }

    public void setPinnedQuestId(String questId) {
        this.pinnedQuestId = (questId == null) ? "" : questId;
    }

    public boolean isPinned(String questId) {
        return questId != null && !questId.isEmpty() && questId.equals(this.pinnedQuestId);
    }

    public Map<String, Integer> getActiveQuests() {
        return Collections.unmodifiableMap(activeQuests);
    }

    public Set<String> getClaimedQuests() {
        return Collections.unmodifiableSet(claimedQuests);
    }

    public boolean isQuestActive(String questId) {
        return activeQuests.containsKey(questId);
    }

    public boolean isQuestClaimed(String questId) {
        return claimedQuests.contains(questId);
    }

    public int getProgress(String questId) {
        return activeQuests.getOrDefault(questId, 0);
    }

    public Map<String, net.minecraft.core.BlockPos> getQuestTargetPositions() {
        return Collections.unmodifiableMap(questTargetPositions);
    }

    public void setQuestTargetPos(String questId, net.minecraft.core.BlockPos pos) {
        if (questId != null && pos != null) {
            questTargetPositions.put(questId, pos.immutable());
        }
    }

    public net.minecraft.core.BlockPos getQuestTargetPos(String questId) {
        return questTargetPositions.get(questId);
    }

    public void clearQuestTargetPos(String questId) {
        if (questId != null) {
            questTargetPositions.remove(questId);
        }
    }

    public int getGuildQuestsCompletedInRank() {
        return guildQuestsCompletedInRank;
    }

    public void resetAllQuests() {
        this.activeQuests.clear();
        this.claimedQuests.clear();
        this.questTargetPositions.clear();
        this.guildQuestsCompletedInRank = 0;
        this.pinnedQuestId = "";
    }

    public boolean acceptQuest(String questId) {
        Quest quest = QuestRegistry.getQuest(questId);
        if (quest == null) {
            return false;
        }
        if (isQuestActive(questId)) {
            return false;
        }
        if (!quest.repeatable() && isQuestClaimed(questId)) {
            return false;
        }
        activeQuests.put(questId, 0);
        return true;
    }

    public boolean failQuest(String questId) {
        if (questId != null && questId.equals(this.pinnedQuestId)) {
            this.pinnedQuestId = "";
        }
        if (questId != null) {
            this.questTargetPositions.remove(questId);
        }
        return this.activeQuests.remove(questId) != null;
    }

    public boolean addProgress(String questId, int amount) {
        if (!isQuestActive(questId)) {
            return false;
        }
        Quest quest = QuestRegistry.getQuest(questId);
        if (quest == null) {
            return false;
        }

        int current = getProgress(questId);
        if (current >= quest.targetCount()) {
            return false;
        }

        int updated = Math.min(quest.targetCount(), current + amount);
        activeQuests.put(questId, updated);
        return true;
    }

    public void setProgress(String questId, int progress) {
        if (isQuestActive(questId)) {
            Quest quest = QuestRegistry.getQuest(questId);
            int max = (quest != null) ? quest.targetCount() : progress;
            activeQuests.put(questId, Math.min(max, Math.max(0, progress)));
        }
    }

    public boolean isCompleted(String questId) {
        return isCompleted(questId, null);
    }

    public boolean isCompleted(String questId, net.minecraft.world.entity.player.Player player) {
        Quest quest = QuestRegistry.getQuest(questId);
        if (quest == null || !isQuestActive(questId)) {
            return false;
        }
        if (quest.type() == QuestType.COLLECT_ITEMS && quest.requiredItem() != null) {
            if (player != null) {
                return player.getInventory().countItem(quest.requiredItem()) >= quest.targetCount();
            }
            return false;
        }
        return getProgress(questId) >= quest.targetCount();
    }

    public boolean claimReward(String questId, ServerPlayer player) {
        if (!isCompleted(questId, player) || isQuestClaimed(questId)) {
            return false;
        }

        Quest quest = QuestRegistry.getQuest(questId);
        if (quest == null) {
            return false;
        }

        // Si es misión de recolección/entrega de ítems, consumir del inventario
        if (quest.type() == QuestType.COLLECT_ITEMS && quest.requiredItem() != null) {
            if (player.getInventory().countItem(quest.requiredItem()) < quest.targetCount()) {
                return false;
            }
            int remaining = quest.targetCount();
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack itemStack = player.getInventory().getItem(i);
                if (!itemStack.isEmpty() && itemStack.getItem() == quest.requiredItem()) {
                    int toTake = Math.min(remaining, itemStack.getCount());
                    itemStack.shrink(toTake);
                    remaining -= toTake;
                    if (remaining <= 0)
                        break;
                }
            }
        }

        // Move to claimed (las misiones repetibles quedan disponibles nuevamente tras entregar)
        activeQuests.remove(questId);
        questTargetPositions.remove(questId);
        if (questId.equals(this.pinnedQuestId)) {
            this.pinnedQuestId = "";
        }
        if (!quest.repeatable()) {
            claimedQuests.add(questId);
        }

        com.pablo.tenseicraft.data.PlayerRpgData preRpgData = player
                .getData(com.pablo.tenseicraft.data.ModAttachments.PLAYER_RPG_DATA);
        boolean isGuildQuest = !quest.isMain()
                && (quest.faction() == null || quest.faction() == com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD);
        float guildRewardMult = (isGuildQuest && preRpgData != null)
                ? com.pablo.tenseicraft.data.FactionType.getGuildRewardMultiplier(
                        preRpgData.getFactionStanding(com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD))
                : 1.0f;

        // Give XP (both vanilla XP and RPG XP if blessed by a God; escalado por rango mineral del Gremio)
        int scaledRewardXp = Math.round(quest.rewardXp() * guildRewardMult);
        if (scaledRewardXp > 0) {
            player.giveExperiencePoints(scaledRewardXp);
            if (preRpgData != null && preRpgData.hasDivineBlessingUnlocked()) {
                boolean isFactionBounty = quest.faction() == com.pablo.tenseicraft.data.FactionType.SPIRITUAL_REAPERS
                        || quest.faction() == com.pablo.tenseicraft.data.FactionType.COURT_MAGES;
                int rpgXpGain = isFactionBounty
                        ? Math.max(120, scaledRewardXp / 2)
                        : Math.max(40, scaledRewardXp / 3);
                preRpgData.addRpgXp(player, rpgXpGain);
                net.minecraft.network.chat.Component sourceComp = quest.isMain()
                        ? net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.main")
                        : (isFactionBounty && quest.faction() != null
                                ? net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.faction", quest.faction().getDisplayNameComponent())
                                : net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.guild"));
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "tenseicraft.quest.claimed.rpg_xp", rpgXpGain, scaledRewardXp, sourceComp));
            }
        }

        // Give items (Tencs / Tencs Reales van directamente a la bolsa virtual de Tencs, escalados por jerarquía del Gremio)
        ItemStack rewardStack = quest.createRewardItemStack();
        if (!rewardStack.isEmpty()) {
            if (rewardStack.is(com.pablo.tenseicraft.items.ModItems.TENC.get())
                    || rewardStack.is(com.pablo.tenseicraft.items.ModItems.ROYAL_TENC.get())) {
                long unit = rewardStack.is(com.pablo.tenseicraft.items.ModItems.ROYAL_TENC.get())
                        ? com.pablo.tenseicraft.items.RoyalTencItem.TENC_VALUE
                        : 1L;
                long tencReward = Math.max(1L, Math.round((double) rewardStack.getCount() * unit * guildRewardMult));
                com.pablo.tenseicraft.economy.TencEconomyHelper.deposit(player, tencReward);
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "tenseicraft.quest.claimed.tencs",
                        com.pablo.tenseicraft.items.WantedPosterItem.formatTencs(tencReward)));
            } else {
                boolean added = player.getInventory().add(rewardStack);
                if (!added && !rewardStack.isEmpty()) {
                    ItemEntity itemEntity = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5,
                            player.getZ(), rewardStack);
                    player.level().addFreshEntity(itemEntity);
                }
            }
        }

        // Otorgar Reputación / Relación de Facción (y Medalla Mineral del Gremio al subir de jerarquía)
        com.pablo.tenseicraft.data.PlayerRpgData rpgData = preRpgData;
        if (rpgData != null) {
            boolean changed = false;
            com.pablo.tenseicraft.data.FactionType targetFaction = quest.faction() != null
                    ? quest.faction()
                    : com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD;

            if (targetFaction == com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD && !quest.isMain()) {
                // Progresión exacta del Gremio: cada 15 misiones de tu rango actual (o superior) subís al siguiente rango jerárquico
                int playerRankIdx = rpgData.getRank().getIndex();
                boolean countsForRankUp = quest.requiredRank().getIndex() >= playerRankIdx
                        || DailyQuestManager.isTimedGuildContractId(questId)
                        || questId.startsWith("capital_errand_");
                int prevStanding = rpgData.getFactionStanding(targetFaction);
                int prevTier = targetFaction.getHierarchyTier(prevStanding);

                if (countsForRankUp && prevTier < 7) {
                    this.guildQuestsCompletedInRank++;
                    int[] tierThresholds = {0, 40, 100, 180, 280, 400, 550, 750};
                    if (this.guildQuestsCompletedInRank >= QUESTS_PER_GUILD_RANK_UP) {
                        this.guildQuestsCompletedInRank = 0;
                        int nextTier = Math.min(7, prevTier + 1);
                        int targetStanding = tierThresholds[nextTier];
                        if (targetStanding > prevStanding) {
                            rpgData.addFactionStanding(targetFaction, targetStanding - prevStanding);
                        }
                        net.minecraft.network.chat.Component newTierComp = targetFaction.getRelationTitleComponent(targetStanding);
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                "tenseicraft.quest.claimed.faction_tier_up", targetFaction.getDisplayNameComponent(), newTierComp));

                        ItemStack medal = com.pablo.tenseicraft.items.GuildMedalItem.createMedalForTier(nextTier);
                        if (!medal.isEmpty()) {
                            if (!player.addItem(medal.copy())) {
                                player.drop(medal.copy(), false);
                            }
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.medal.awarded", medal.getHoverName()));
                        }
                    } else {
                        // Mantener el standing proporcional dentro del tier actual sin adelantar el ascenso antes de las 15 misiones
                        int curBase = tierThresholds[prevTier];
                        int nextThresh = tierThresholds[Math.min(7, prevTier + 1)];
                        int span = Math.max(1, nextThresh - curBase - 1);
                        int desiredStanding = curBase + (span * this.guildQuestsCompletedInRank) / QUESTS_PER_GUILD_RANK_UP;
                        if (desiredStanding > prevStanding) {
                            rpgData.addFactionStanding(targetFaction, desiredStanding - prevStanding);
                        }
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                "tenseicraft.quest.guild_rank_progress",
                                this.guildQuestsCompletedInRank, QUESTS_PER_GUILD_RANK_UP));
                    }
                    changed = true;
                }
            } else if (quest.rewardFactionStanding() > 0) {
                int prevStanding = rpgData.getFactionStanding(targetFaction);
                String prevTierKey = targetFaction.getRelationTierKey(prevStanding);
                int newStanding = rpgData.addFactionStanding(targetFaction, quest.rewardFactionStanding());
                String newTierKey = targetFaction.getRelationTierKey(newStanding);
                net.minecraft.network.chat.Component newTierComp = targetFaction.getRelationTitleComponent(newStanding);
                player.sendSystemMessage(net.minecraft.network.chat.Component.empty()
                        .append(targetFaction.getBadge())
                        .append(" ")
                        .append(net.minecraft.network.chat.Component.translatable(
                                "tenseicraft.quest.claimed.faction_standing",
                                quest.rewardFactionStanding(), newStanding, targetFaction.getMaxStanding(), newTierComp)));
                if (!prevTierKey.equals(newTierKey)) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                            "tenseicraft.quest.claimed.faction_tier_up", targetFaction.getDisplayNameComponent(), newTierComp));
                }
                changed = true;
            }

            if (targetFaction == com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD && quest.rewardReputation() > 0) {
                rpgData.addReputation(quest.rewardReputation());
                player.sendSystemMessage(net.minecraft.network.chat.Component
                        .translatable("tenseicraft.quest.claimed.reputation", quest.rewardReputation())
                        .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD));
                changed = true;
            }

            if (changed) {
                com.pablo.tenseicraft.network.ModNetworking.syncToPlayer(player);
            }

            if (targetFaction == com.pablo.tenseicraft.data.FactionType.COURT_MAGES && !rpgData.hasManaZoneUnlocked()) {
                com.pablo.tenseicraft.magic.GrimoireElementHelper.grantManaZone(player, rpgData);
            }
        }

        // Si el jugador completó TODOS los contratos del tablón horario del Gremio, reiniciar inmediatamente con un lote nuevo
        if (DailyQuestManager.isTimedGuildContractId(questId)) {
            long currentCycle = getGuildBoardCycle();
            List<String> cycleIds = DailyQuestManager.getCycleQuestIds(currentCycle);
            boolean allClaimed = true;
            for (String cid : cycleIds) {
                if (!this.claimedQuests.contains(cid)) {
                    allClaimed = false;
                    break;
                }
            }
            if (allClaimed) {
                this.claimedQuests.removeIf(DailyQuestManager::isTimedGuildContractId);
                this.guildBoardCycle = currentCycle + 1L;
                this.guildBoardStartMs = System.currentTimeMillis();
                com.pablo.tenseicraft.data.AdventurerRank r = (rpgData != null)
                        ? rpgData.getRank()
                        : com.pablo.tenseicraft.data.AdventurerRank.F;
                DailyQuestManager.getHourlyGuildQuests(this, r);
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("tenseicraft.quest.guild_board.all_completed_reset"));
            }
        }

        // Sound effect
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);

        if (quest.isMain()) {
            com.pablo.tenseicraft.events.QuestEvents.syncMainQuests(player, true);
        }
        return true;
    }

    public boolean completeMainQuestAuto(String questId, ServerPlayer player) {
        if (isQuestClaimed(questId)) {
            return false;
        }
        Quest quest = QuestRegistry.getQuest(questId);
        if (quest == null || !quest.isMain()) {
            return false;
        }

        activeQuests.remove(questId);
        if (questId.equals(this.pinnedQuestId)) {
            this.pinnedQuestId = "";
        }
        claimedQuests.add(questId);

        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player
                .getData(com.pablo.tenseicraft.data.ModAttachments.PLAYER_RPG_DATA);
        com.pablo.tenseicraft.data.AdventurerRank rank = (rpgData != null)
                ? rpgData.getRank()
                : com.pablo.tenseicraft.data.AdventurerRank.F;
        int lvl = (rpgData != null) ? rpgData.getRpgLevel() : 1;

        int vanillaXp = QuestRegistry.computeMainQuestVanillaXp(rank);
        int rpgXp = QuestRegistry.computeMainQuestRpgXp(rank, lvl);

        player.giveExperiencePoints(vanillaXp);
        player.sendSystemMessage(net.minecraft.network.chat.Component.empty());
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                "tenseicraft.quest.main_completed.header", quest.getTitle()));

        if (rpgData != null && rpgData.hasDivineBlessingUnlocked()) {
            if (rpgData.isAtMilestoneCap()) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "tenseicraft.quest.main_completed.cap", vanillaXp));
            } else {
                rpgData.addRpgXp(player, rpgXp);
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "tenseicraft.quest.main_completed.rpg_xp", rpgXp, rank.getName(), vanillaXp));
            }
        } else {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "tenseicraft.quest.main_completed.vanilla_only", vanillaXp));
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.empty());

        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        com.pablo.tenseicraft.network.ModNetworking.sendQuestToast(player, quest.titleKey(), "tenseicraft.quest.toast.completed", true);
        return true;
    }

    public void copyFrom(PlayerQuestData other) {
        this.activeQuests.clear();
        this.activeQuests.putAll(other.activeQuests);
        this.claimedQuests.clear();
        this.claimedQuests.addAll(other.claimedQuests);
        this.questTargetPositions.clear();
        this.questTargetPositions.putAll(other.questTargetPositions);
        this.guildQuestsCompletedInRank = other.guildQuestsCompletedInRank;
        this.lastDailyDay = other.lastDailyDay;
        this.guildBoardStartMs = other.guildBoardStartMs;
        this.guildBoardCycle = other.guildBoardCycle;
        this.pinnedQuestId = other.pinnedQuestId;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("LastDailyDay", lastDailyDay);
        tag.putLong("GuildBoardStartMs", guildBoardStartMs);
        tag.putLong("GuildBoardCycle", guildBoardCycle);
        tag.putString("PinnedQuestId", pinnedQuestId);
        tag.putInt("GuildQuestsInRank", guildQuestsCompletedInRank);

        ListTag activeList = new ListTag();
        for (Map.Entry<String, Integer> entry : activeQuests.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putString("Id", entry.getKey());
            entryTag.putInt("Progress", entry.getValue());
            activeList.add(entryTag);
        }
        tag.put("ActiveQuests", activeList);

        ListTag claimedList = new ListTag();
        for (String id : claimedQuests) {
            claimedList.add(StringTag.valueOf(id));
        }
        tag.put("ClaimedQuests", claimedList);

        ListTag targetPosList = new ListTag();
        for (Map.Entry<String, net.minecraft.core.BlockPos> entry : questTargetPositions.entrySet()) {
            CompoundTag pTag = new CompoundTag();
            pTag.putString("Id", entry.getKey());
            pTag.putInt("X", entry.getValue().getX());
            pTag.putInt("Y", entry.getValue().getY());
            pTag.putInt("Z", entry.getValue().getZ());
            targetPosList.add(pTag);
        }
        tag.put("QuestTargetPositions", targetPosList);

        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        activeQuests.clear();
        claimedQuests.clear();
        questTargetPositions.clear();
        this.pinnedQuestId = tag.contains("PinnedQuestId", Tag.TAG_STRING) ? tag.getString("PinnedQuestId") : "";
        this.guildQuestsCompletedInRank = tag.contains("GuildQuestsInRank", Tag.TAG_INT) ? tag.getInt("GuildQuestsInRank") : 0;

        if (tag.contains("LastDailyDay", Tag.TAG_LONG)) {
            this.lastDailyDay = tag.getLong("LastDailyDay");
        }
        if (tag.contains("GuildBoardStartMs", Tag.TAG_LONG)) {
            this.guildBoardStartMs = tag.getLong("GuildBoardStartMs");
        }
        if (tag.contains("GuildBoardCycle", Tag.TAG_LONG)) {
            this.guildBoardCycle = tag.getLong("GuildBoardCycle");
        }

        if (tag.contains("ActiveQuests", Tag.TAG_LIST)) {
            ListTag activeList = tag.getList("ActiveQuests", Tag.TAG_COMPOUND);
            for (int i = 0; i < activeList.size(); i++) {
                CompoundTag entryTag = activeList.getCompound(i);
                String id = entryTag.getString("Id");
                int progress = entryTag.getInt("Progress");
                activeQuests.put(id, progress);
            }
        }

        if (tag.contains("ClaimedQuests", Tag.TAG_LIST)) {
            ListTag claimedList = tag.getList("ClaimedQuests", Tag.TAG_STRING);
            for (int i = 0; i < claimedList.size(); i++) {
                claimedQuests.add(claimedList.getString(i));
            }
        }

        if (tag.contains("QuestTargetPositions", Tag.TAG_LIST)) {
            ListTag targetPosList = tag.getList("QuestTargetPositions", Tag.TAG_COMPOUND);
            for (int i = 0; i < targetPosList.size(); i++) {
                CompoundTag pTag = targetPosList.getCompound(i);
                String id = pTag.getString("Id");
                questTargetPositions.put(id, new net.minecraft.core.BlockPos(
                        pTag.getInt("X"), pTag.getInt("Y"), pTag.getInt("Z")));
            }
        }
    }
}
