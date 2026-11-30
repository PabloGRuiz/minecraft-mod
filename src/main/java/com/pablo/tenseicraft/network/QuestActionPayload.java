package com.pablo.tenseicraft.network;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.quests.PlayerQuestData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record QuestActionPayload(String questId, int actionType) implements CustomPacketPayload {

    public static final int ACTION_ACCEPT = 0;
    public static final int ACTION_CLAIM = 1;
    public static final int ACTION_TOGGLE_PIN = 2;

    public static final Type<QuestActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "quest_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuestActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    QuestActionPayload::questId,
                    ByteBufCodecs.VAR_INT,
                    QuestActionPayload::actionType,
                    QuestActionPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(QuestActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PlayerQuestData data = player.getData(ModAttachments.PLAYER_QUEST_DATA);
                if (data == null) {
                    return;
                }

                String qId = payload.questId();
                if (payload.actionType() == ACTION_TOGGLE_PIN) {
                    if (qId != null && qId.equals(data.getPinnedQuestId())) {
                        data.setPinnedQuestId("");
                    } else if (qId != null) {
                        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
                        boolean active = data.isQuestActive(qId)
                                || ("alice_spiritual_trial".equals(qId) && rpgData != null && rpgData.isAliceQuestActive());
                        if (active) {
                            data.setPinnedQuestId(qId);
                        }
                    }
                    ModNetworking.syncQuestsToPlayer(player);
                    return;
                }

                boolean isAliceQuest = "alice_spiritual_trial".equals(qId) || "alice_cultist_hunt".equals(qId);
                if (isAliceQuest) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                            "tenseicraft.quest.action.alice_direct"));
                    return;
                }

                com.pablo.tenseicraft.quests.Quest targetQuest = com.pablo.tenseicraft.quests.QuestRegistry.getQuest(qId);
                boolean isMainQuest = (targetQuest != null && targetQuest.isMain());
                com.pablo.tenseicraft.data.FactionType faction = (targetQuest != null && targetQuest.faction() != null)
                        ? targetQuest.faction()
                        : com.pablo.tenseicraft.data.FactionType.ADVENTURERS_GUILD;

                if (payload.actionType() == ACTION_ACCEPT) {
                    if (isMainQuest) {
                        String prereq = targetQuest.prerequisiteId();
                        if (prereq == null || data.isQuestClaimed(prereq)) {
                            data.acceptQuest(qId);
                            com.pablo.tenseicraft.events.QuestEvents.syncMainQuests(player, false);
                        }
                    } else if (faction == com.pablo.tenseicraft.data.FactionType.SPIRITUAL_REAPERS) {
                        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
                        var nearbyAlice = player.serverLevel().getEntitiesOfClass(
                                com.pablo.tenseicraft.entities.AliceNpcEntity.class,
                                player.getBoundingBox().inflate(8.0)
                        );
                        if (nearbyAlice.isEmpty()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.reapers_talk_alice_accept"));
                            return;
                        }
                        if (rpgData == null || rpgData.getRank().getIndex() < targetQuest.requiredRank().getIndex()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.reapers_rank_required",
                                    targetQuest.requiredRank().getName()));
                            return;
                        }
                        data.acceptQuest(qId);
                    } else if (faction == com.pablo.tenseicraft.data.FactionType.COURT_MAGES) {
                        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
                        var nearbyWizard = player.serverLevel().getEntitiesOfClass(
                                com.pablo.tenseicraft.entities.ElderWizardNpcEntity.class,
                                player.getBoundingBox().inflate(8.0)
                        );
                        if (nearbyWizard.isEmpty()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.court_talk_wizard_accept"));
                            return;
                        }
                        if (rpgData == null || rpgData.getRank().getIndex() < targetQuest.requiredRank().getIndex()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.court_rank_required",
                                    targetQuest.requiredRank().getName()));
                            return;
                        }
                        data.acceptQuest(qId);
                    } else {
                        com.pablo.tenseicraft.data.PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
                        if (rpgData == null || !rpgData.isGuildRegistered()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.guild_not_registered"));
                            return;
                        }

                        var nearbyMasters = player.serverLevel().getEntitiesOfClass(
                                com.pablo.tenseicraft.entities.GuildMasterNpcEntity.class,
                                player.getBoundingBox().inflate(8.0)
                        );
                        if (nearbyMasters.isEmpty()) {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                    "tenseicraft.quest.action.guild_talk_master_accept"));
                            return;
                        }

                        // Asegura que los contratos diarios de hoy estén registrados en el servidor antes de aceptar
                        com.pablo.tenseicraft.quests.DailyQuestManager.getDailyQuests(player.serverLevel(), rpgData.getRank());
                        if (targetQuest != null && targetQuest.type() == com.pablo.tenseicraft.quests.QuestType.DELIVER_LETTER) {
                            com.pablo.tenseicraft.quests.LetterDeliveryManager.startLetterQuest(player, targetQuest, data);
                        } else {
                            data.acceptQuest(qId);
                        }
                    }
                } else if (payload.actionType() == ACTION_CLAIM) {
                    if (!isMainQuest) {
                        if (faction == com.pablo.tenseicraft.data.FactionType.SPIRITUAL_REAPERS) {
                            var nearbyAlice = player.serverLevel().getEntitiesOfClass(
                                    com.pablo.tenseicraft.entities.AliceNpcEntity.class,
                                    player.getBoundingBox().inflate(8.0)
                            );
                            if (nearbyAlice.isEmpty()) {
                                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                        "tenseicraft.quest.action.reapers_talk_alice_claim"));
                                return;
                            }
                        } else if (faction == com.pablo.tenseicraft.data.FactionType.COURT_MAGES) {
                            var nearbyWizard = player.serverLevel().getEntitiesOfClass(
                                    com.pablo.tenseicraft.entities.ElderWizardNpcEntity.class,
                                    player.getBoundingBox().inflate(8.0)
                            );
                            if (nearbyWizard.isEmpty()) {
                                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                        "tenseicraft.quest.action.court_talk_wizard_claim"));
                                return;
                            }
                        } else {
                            var nearbyMasters = player.serverLevel().getEntitiesOfClass(
                                    com.pablo.tenseicraft.entities.GuildMasterNpcEntity.class,
                                    player.getBoundingBox().inflate(8.0)
                            );
                            if (nearbyMasters.isEmpty()) {
                                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                        "tenseicraft.quest.action.guild_talk_master_claim"));
                                return;
                            }
                        }
                    }

                    boolean success = data.claimReward(qId, player);
                    if (!success && targetQuest != null && targetQuest.requiredItem() != null) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                "tenseicraft.quest.action.not_enough_items"));
                    }
                }
                ModNetworking.syncQuestsToPlayer(player);
            }
        });
    }
}
