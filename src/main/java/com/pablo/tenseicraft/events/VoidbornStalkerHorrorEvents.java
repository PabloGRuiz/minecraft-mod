package com.pablo.tenseicraft.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.entities.ModEntities;
import com.pablo.tenseicraft.entities.VoidbornStalkerEntity;
import com.pablo.tenseicraft.world.city.CapitalCityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Gestor nocturno de apariciones y miedo psicológico del Voidborn Stalker:
 * - Aparece de noche en el Overworld de forma súbita entre partículas (común en todos los biomas,
 *   muy común en biomas boscosos / con muchos árboles).
 * - Sistema realista de latidos/respiración: solo se activa si te asustan varias veces seguidas
 *   dentro de una ventana de 25s; dura ~14 segundos desacelerándose gradualmente hasta calmarte
 *   y reiniciarse por completo.
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class VoidbornStalkerHorrorEvents {

    private static final String TAG_RECENT_SCARES = "StalkerRecentScares";
    private static final String TAG_LAST_SCARE_TICK = "StalkerLastScareTick";
    private static final String TAG_HEARTBEAT_END_TICK = "StalkerHeartbeatEndTick";
    private static final String TAG_NEXT_HEARTBEAT = "StalkerNextHeartbeatTick";
    private static final String TAG_NEXT_APPARITION = "StalkerNextApparitionTick";

    private static final long SCARE_CHAIN_WINDOW_TICKS = 500L; // 25 segundos para considerar sustos seguidos
    private static final long HEARTBEAT_DURATION_TICKS = 280L; // ~14 segundos de nerviosismo que se van calmando

    public static void onPlayerScared(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag pData = player.getPersistentData();

        long lastScare = pData.getLong(TAG_LAST_SCARE_TICK);
        int recentScares = pData.getInt(TAG_RECENT_SCARES);

        // Si ya pasaron más de 25s desde el último susto, se reinicia el conteo
        if (now - lastScare > SCARE_CHAIN_WINDOW_TICKS) {
            recentScares = 1;
        } else {
            recentScares++;
        }

        pData.putInt(TAG_RECENT_SCARES, recentScares);
        pData.putLong(TAG_LAST_SCARE_TICK, now);

        // Solo activa los latidos del corazón si fueron 2 o más sustos seguidos
        if (recentScares >= 2) {
            pData.putLong(TAG_HEARTBEAT_END_TICK, now + HEARTBEAT_DURATION_TICKS);
            pData.putLong(TAG_NEXT_HEARTBEAT, now + 4L);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        if (sl.getDifficulty() == Difficulty.PEACEFUL) return;

        long now = sl.getGameTime();
        CompoundTag pData = player.getPersistentData();

        // 1. Latidos de corazón y respiración temporales que se van calmando hasta desaparecer
        long heartbeatEnd = pData.getLong(TAG_HEARTBEAT_END_TICK);
        if (heartbeatEnd > 0L) {
            if (now >= heartbeatEnd) {
                // Ya te tranquilizaste: se apagan los latidos y se reinicia el contador de sustos
                pData.putLong(TAG_HEARTBEAT_END_TICK, 0L);
                pData.putInt(TAG_RECENT_SCARES, 0);
            } else {
                long nextBeat = pData.getLong(TAG_NEXT_HEARTBEAT);
                if (now >= nextBeat) {
                    long remaining = heartbeatEnd - now;
                    // progress: 1.0 recién asustado -> 0.0 casi calmado
                    float intensity = Math.max(0.0F, Math.min(1.0F, (float) remaining / (float) HEARTBEAT_DURATION_TICKS));

                    // Latido rápido al inicio (~0.85s) que se va calmando hasta ~1.8s antes de apagarse
                    long beatInterval = (long) (36L - (intensity * 19L));
                    pData.putLong(TAG_NEXT_HEARTBEAT, now + beatInterval);

                    float vol = 0.25F + (intensity * 0.65F);
                    float pitch = 0.82F + (intensity * 0.24F);
                    player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, vol, pitch);

                    // Respiración agitada suave solo en el pico de nerviosismo
                    if (intensity > 0.45F && sl.random.nextFloat() < 0.32F) {
                        player.playNotifySound(SoundEvents.WARDEN_SNIFF, SoundSource.AMBIENT, 0.28F * intensity, 1.35F);
                    }
                }
            }
        } else {
            // Si pasaron más de 25s desde el último susto aislado, reiniciar contador
            int recent = pData.getInt(TAG_RECENT_SCARES);
            if (recent > 0 && (now - pData.getLong(TAG_LAST_SCARE_TICK)) > SCARE_CHAIN_WINDOW_TICKS) {
                pData.putInt(TAG_RECENT_SCARES, 0);
            }
        }

        // 2. Apariciones nocturnas en el Overworld (común en todos los biomas, muy común en bosques)
        if (!sl.dimension().equals(Level.OVERWORLD)) return;
        long dayTime = sl.getDayTime() % 24000L;
        if (dayTime < 13000L || dayTime > 23000L) return; // Solo de noche

        if (now % 20L != 0L) return;
        if (CapitalCityManager.isInsideInitialCapital(player.blockPosition())) return;

        long nextApparition = pData.getLong(TAG_NEXT_APPARITION);
        if (nextApparition == 0L) {
            pData.putLong(TAG_NEXT_APPARITION, now + 400L + sl.random.nextInt(400));
            return;
        }
        if (now < nextApparition) return;

        boolean wooded = isWoodedBiome(sl, player.blockPosition());
        long cooldown = wooded
                ? (800L + sl.random.nextInt(600))   // 40–70s en bosques
                : (1600L + sl.random.nextInt(1000)); // 80–130s en otros biomas
        pData.putLong(TAG_NEXT_APPARITION, now + cooldown);

        float chance = wooded ? 0.72F : 0.42F;
        if (sl.random.nextFloat() > chance) return;

        AABB checkArea = player.getBoundingBox().inflate(42.0D);
        if (!sl.getEntitiesOfClass(VoidbornStalkerEntity.class, checkArea).isEmpty()) {
            return;
        }

        trySpawnNightApparition(sl, player, sl.random);
    }

    private static boolean isWoodedBiome(ServerLevel sl, BlockPos pos) {
        Holder<Biome> biome = sl.getBiome(pos);
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE)) {
            return true;
        }
        String key = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        return key.contains("forest") || key.contains("taiga") || key.contains("jungle")
                || key.contains("grove") || key.contains("wood");
    }

    private static void trySpawnNightApparition(ServerLevel sl, ServerPlayer player, RandomSource random) {
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double dist = 13.0D + random.nextDouble() * 9.0D;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos spawnPos = new BlockPos(x, y, z);
            if (Math.abs(y - player.getY()) > 10) continue;
            if (CapitalCityManager.isInsideInitialCapital(spawnPos)) continue;
            if (!sl.getBlockState(spawnPos.below()).isSolidRender(sl, spawnPos.below())) continue;
            if (!sl.getBlockState(spawnPos).isAir() || !sl.getBlockState(spawnPos.above()).isAir()) continue;

            VoidbornStalkerEntity stalker = ModEntities.VOIDBORN_STALKER.get().create(sl);
            if (stalker == null) return;

            stalker.moveTo(x + 0.5D, y, z + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            stalker.finalizeSpawn(sl, sl.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
            sl.addFreshEntity(stalker);
            VoidbornStalkerEntity.spawnApparitionParticles(sl, stalker.position());

            // 35% de las veces aparece de golpe directo frente al jugador (grito si solo asusta, rugido si ataca)
            if (random.nextFloat() < 0.35F) {
                stalker.triggerJumpscareAmbush(sl, player);
            }
            // Si queda acechando a lo lejos, permanece en silencio entre partículas hasta provocar con Creeper o acercarte
            return;
        }
    }
}
