package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.config.RpgServerConfig;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.entities.ModEntities;
import com.pablo.tenseicraft.entities.TrueHeroLeoEntity;
import com.pablo.tenseicraft.items.WantedPosterItem;
import com.pablo.tenseicraft.world.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * Patrullas de Detención del Gremio y la Corte:
 * - Antes de alcanzar el umbral de El Verdadero Héroe Leo, jugadores con reputación -100
 *   y recompensa activa son interceptados periódicamente por escuadrones de Aventureros,
 *   Magos de la Corte y Segadores Espirituales según la gravedad de su recompensa.
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class BountyPatrolEvents {

    private static final String TAG_PATROL_ENFORCER = "TenseiPatrolEnforcer";
    private static final long PATROL_COOLDOWN_TICKS = 7_200L; // 6 minutos

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer() == null) return;
        ServerLevel overworld = event.getServer().overworld();
        if (overworld == null || overworld.getGameTime() % 160L != 0L) return;

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            trySpawnDetentionPatrol(player);
        }
    }

    public static boolean trySpawnDetentionPatrol(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!(player.level() instanceof ServerLevel sl)) {
            return false;
        }
        if (sl.dimension().equals(ModDimensions.ASTRAL_LEVEL) || sl.dimension().equals(ModDimensions.VOID_TRIAL_LEVEL)) {
            return false;
        }

        PlayerRpgData data = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (data == null) return false;
        if (data.getReputationScore() > -100) return false;

        long bounty = data.getBounty();
        long leoThreshold = RpgServerConfig.getLeoHuntRequiredBounty();
        if (bounty < 1000L || bounty >= leoThreshold) {
            return false;
        }

        long gameTime = sl.getGameTime();
        long lastPatrol = data.getLastPatrolTick();
        if (lastPatrol > 0L && (gameTime - lastPatrol) < PATROL_COOLDOWN_TICKS) {
            return false;
        }

        // No spawnear si ya hay una patrulla o un Leo activos cerca
        List<Mob> existingEnforcers = sl.getEntitiesOfClass(
                Mob.class,
                player.getBoundingBox().inflate(96.0D),
                m -> m.isAlive() && (m.getTags().contains(TAG_PATROL_ENFORCER) || m instanceof TrueHeroLeoEntity)
        );
        if (!existingEnforcers.isEmpty()) {
            return false;
        }

        RandomSource rand = sl.getRandom();
        int spawned = 0;

        if (bounty < 25_000L) {
            // Nivel 1: 2 Aventureros + 1 Mago de la Corte
            spawned += spawnPatrolMember(sl, ModEntities.ADVENTURER_NPC.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.ADVENTURER_NPC.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.COURT_MAGE.get(), player, rand);
        } else if (bounty < 60_000L) {
            // Nivel 2: 2 Aventureros + 1 Mago de la Corte + 1 Segador Espiritual
            spawned += spawnPatrolMember(sl, ModEntities.ADVENTURER_NPC.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.ADVENTURER_NPC.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.COURT_MAGE.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.SPIRITUAL_REAPER.get(), player, rand);
        } else {
            // Nivel 3 (60k - 99k): 2 Segadores Espirituales + 2 Magos de la Corte + 1 Aventurero
            spawned += spawnPatrolMember(sl, ModEntities.SPIRITUAL_REAPER.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.SPIRITUAL_REAPER.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.COURT_MAGE.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.COURT_MAGE.get(), player, rand);
            spawned += spawnPatrolMember(sl, ModEntities.ADVENTURER_NPC.get(), player, rand);
        }

        if (spawned <= 0) {
            return false;
        }

        data.setLastPatrolTick(gameTime);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.05F);
        String bountyStr = WantedPosterItem.formatTencs(bounty);
        player.displayClientMessage(Component.translatable("tenseicraft.patrol.actionbar", bountyStr), true);
        player.sendSystemMessage(Component.translatable("tenseicraft.patrol.chat", spawned, bountyStr));
        return true;
    }

    private static <T extends Mob> int spawnPatrolMember(ServerLevel sl, EntityType<T> type, ServerPlayer target, RandomSource rand) {
        BlockPos pos = findPatrolPos(sl, target.blockPosition(), rand);
        T mob = type.create(sl);
        if (mob == null) return 0;

        mob.moveTo(pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        mob.addTag(TAG_PATROL_ENFORCER);
        mob.setTarget(target);
        sl.addFreshEntity(mob);
        return 1;
    }

    private static BlockPos findPatrolPos(ServerLevel level, BlockPos center, RandomSource rand) {
        for (int i = 0; i < 12; i++) {
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = 14.0D + rand.nextDouble() * 8.0D;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 2) y = center.getY();
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) {
                return p;
            }
        }
        return center.offset(12, 1, 0);
    }
}
