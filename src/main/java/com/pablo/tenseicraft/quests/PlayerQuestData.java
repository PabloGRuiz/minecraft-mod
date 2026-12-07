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

    private final Map<String, Integer> activeQuests = new LinkedHashMap<>();
    private final Set<String> claimedQuests = new HashSet<>();
    private long lastDailyDay = -1;
    private String pinnedQuestId = "";

    public PlayerQuestData() {
    }

    public long getLastDailyDay() {
        return lastDailyDay;
    }

    public void checkDailyReset(long currentDay) {
        if (this.lastDailyDay != -1 && currentDay > this.lastDailyDay) {
            // Remover misiones diarias expiradas de días anteriores
            this.activeQuests.keySet().removeIf(id -> id.startsWith("daily_"));
            this.claimedQuests.removeIf(id -> id.startsWith("daily_"));
            if (this.pinnedQuestId.startsWith("daily_")) {
                this.pinnedQuestId = "";
            }
        }
        this.lastDailyDay = currentDay;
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

    public void resetAllQuests() {
        this.activeQuests.clear();
        this.claimedQuests.clear();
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
        if (questId.equals(this.pinnedQuestId)) {
            this.pinnedQuestId = "";
        }
        if (!quest.repeatable()) {
            claimedQuests.add(questId);
        }

        // Give XP (both vanilla XP and RPG XP if blessed by a God)
        if (quest.rewardXp() > 0) {
            player.giveExperiencePoints(quest.rewardXp());
            com.pablo.tenseicraft.data.PlayerRpgData rpgData = player
                    .getData(com.pablo.tenseicraft.data.ModAttachments.PLAYER_RPG_DATA);
            if (rpgData != null && rpgData.hasDivineBlessingUnlocked()) {
                boolean isFactionBounty = quest.faction() == com.pablo.tenseicraft.data.FactionType.SPIRITUAL_REAPERS
                        || quest.faction() == com.pablo.tenseicraft.data.FactionType.COURT_MAGES;
                int rpgXpGain = isFactionBounty
                        ? Math.max(120, quest.rewardXp() / 2)
                        : Math.max(40, quest.rewardXp() / 3);
                rpgData.addRpgXp(player, rpgXpGain);
                net.minecraft.network.chat.Component sourceComp = quest.isMain()
                        ? net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.main")
                        : (isFactionBounty && quest.faction() != null
                                ? net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.faction", quest.faction().getDisplayNameComponent())
                                : net.minecraft.network.chat.Component.translatable("tenseicraft.quest.source.guild"));
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "tenseicraft.quest.claimed.rpg_xp", rpgXpGain, quest.rewardXp(), sourceComp));
            }
        }

        // Give items (Tencs / Tencs Reales van directamente a la bolsa virtual de Tencs)
        ItemStack rewardStack = quest.createRewardItemStack();
        if (!rewardStack.isEmpty()) {
            if (rewardStack.is(com.pablo.tenseicraft.items.ModItems.TENC.get())
                    || rewardStack.is(com.pablo.tenseicraft.items.ModItems.ROYAL_TENC.get())) {
                long unit = rewardStack.is(com.pablo.tenseicraft.items.ModItems.ROYAL_TENC.get())
                        ? com.pablo.tenseicraft.items.RoyalTencItem.TENC_VALUE
                        : 1L;
                long tencReward = (long) rewardStack.getCount() * unit;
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

        // Otorgar Reputación / Relación de Facción
        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player
                .getData(com.pablo.tenseicraft.data.ModAttachments.PLAYER_RPG_DATA);
        if (rpgData != null) {
            boolean changed = false;
            com.pablo.tenseicraft.data.FactionType targetFaction = quest.faction() != null
                    ? quest.faction()
                    : com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD;

            if (quest.rewardFactionStanding() > 0) {
                String prevTierKey = targetFaction.getRelationTierKey(rpgData.getFactionStanding(targetFaction));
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
        this.lastDailyDay = other.lastDailyDay;
        this.pinnedQuestId = other.pinnedQuestId;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("LastDailyDay", lastDailyDay);
        tag.putString("PinnedQuestId", pinnedQuestId);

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

        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        activeQuests.clear();
        claimedQuests.clear();
        this.pinnedQuestId = tag.contains("PinnedQuestId", Tag.TAG_STRING) ? tag.getString("PinnedQuestId") : "";

        if (tag.contains("LastDailyDay", Tag.TAG_LONG)) {
            this.lastDailyDay = tag.getLong("LastDailyDay");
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
    }
}
