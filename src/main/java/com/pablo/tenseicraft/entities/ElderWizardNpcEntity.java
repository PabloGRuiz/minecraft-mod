package com.pablo.tenseicraft.entities;

import com.pablo.tenseicraft.data.AdventurerRank;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.network.OpenNpcDialoguePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hechicero Anciano (Torre del Mago / Hechiceros de la Corte).
 * Temporalmente aparece en las aldeas hasta construir la Torre del Mago.
 * Entrega el Grimorio Personal invocable con [X] al alcanzar el Rango D.
 */
public class ElderWizardNpcEntity extends PathfinderMob {

    private final Map<UUID, Integer> affinityMap = new HashMap<>();

    public ElderWizardNpcEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public int getAffinity(Player player) {
        if (player == null) return 0;
        return affinityMap.getOrDefault(player.getUUID(), 0);
    }

    public void addAffinity(Player player, int amount) {
        if (player == null) return;
        int current = getAffinity(player);
        int next = Math.max(0, Math.min(100, current + amount));
        affinityMap.put(player.getUUID(), next);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        this.setCustomName(Component.translatable("tenseicraft.npc.elder_wizard.custom_name"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        return data;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PlayerRpgData data = serverPlayer.getData(ModAttachments.PLAYER_RPG_DATA);
            if (data == null) {
                return InteractionResult.SUCCESS;
            }

            AdventurerRank rank = data.getRank();
            boolean hasGrimoire = data.hasCourtGrimoire();
            com.pablo.tenseicraft.quests.PlayerQuestData questData = serverPlayer.getData(ModAttachments.PLAYER_QUEST_DATA);
            boolean trialActive = questData != null && questData.isQuestActive("court_magic_initiation");
            boolean trialCompleted = questData != null && (questData.isCompleted("court_magic_initiation") || questData.isQuestClaimed("court_magic_initiation"));

            if (data.getFactionStanding(com.pablo.tenseicraft.data.FactionType.COURT_MAGES) > 0 && !data.hasManaZoneUnlocked()) {
                com.pablo.tenseicraft.magic.GrimoireElementHelper.grantManaZone(serverPlayer, data);
            }
            String dialogue;

            if (hasGrimoire) {
                dialogue = data.isGrimoireRankCSpellClaimed()
                        ? Component.translatable("tenseicraft.npc.elder_wizard.dialogue.rank_c", player.getName()).getString()
                        : Component.translatable("tenseicraft.npc.elder_wizard.dialogue.has_grimoire", player.getName()).getString();
            } else if (rank.getIndex() >= AdventurerRank.D.getIndex()) {
                if (trialCompleted) {
                    dialogue = Component.translatable("tenseicraft.npc.elder_wizard.dialogue.trial_passed", player.getName()).getString();
                } else if (trialActive) {
                    dialogue = Component.translatable("tenseicraft.npc.elder_wizard.dialogue.trial_in_progress", player.getName()).getString();
                } else {
                    dialogue = Component.translatable("tenseicraft.npc.elder_wizard.dialogue.awaken", rank.getName(), player.getName()).getString();
                }
            } else {
                dialogue = Component.translatable("tenseicraft.npc.elder_wizard.dialogue.locked").getString();
            }

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 0.65F, 1.15F);

            PacketDistributor.sendToPlayer(serverPlayer, new OpenNpcDialoguePayload(
                    this.getId(),
                    Component.translatable("entity.tenseicraft.elder_wizard").getString(),
                    "elder_wizard",
                    0,
                    rank.getIndex(),
                    getAffinity(player),
                    false,
                    false,
                    0L,
                    false,
                    0,
                    hasGrimoire,
                    0,
                    false,
                    0,
                    false,
                    dialogue
            ));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }
}
