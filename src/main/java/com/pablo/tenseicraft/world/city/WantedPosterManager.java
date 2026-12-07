package com.pablo.tenseicraft.world.city;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.blocks.WantedPosterBlock;
import com.pablo.tenseicraft.blocks.WantedPosterBlockEntity;
import com.pablo.tenseicraft.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Administra los Carteles de Se Busca colocados automáticamente en las murallas de la Capital Real
 * cuando los jugadores alcanzan reputación -100 y acumulan recompensa por sus fechorías.
 */
public class WantedPosterManager {

    private static final String SAVED_DATA_KEY = "tenseicraft_wanted_posters";

    public static class WantedPosterSavedData extends SavedData {
        private final Map<UUID, List<BlockPos>> postersByPlayer = new HashMap<>();

        public WantedPosterSavedData() {}

        public static WantedPosterSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
            WantedPosterSavedData data = new WantedPosterSavedData();
            ListTag playersTag = tag.getList("Players", Tag.TAG_COMPOUND);
            for (int i = 0; i < playersTag.size(); i++) {
                CompoundTag pTag = playersTag.getCompound(i);
                if (!pTag.hasUUID("UUID")) continue;
                UUID uuid = pTag.getUUID("UUID");
                long[] posArr = pTag.getLongArray("Positions");
                List<BlockPos> list = new ArrayList<>(posArr.length);
                for (long packed : posArr) {
                    list.add(BlockPos.of(packed));
                }
                if (!list.isEmpty()) {
                    data.postersByPlayer.put(uuid, list);
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag playersTag = new ListTag();
            for (Map.Entry<UUID, List<BlockPos>> entry : postersByPlayer.entrySet()) {
                List<BlockPos> list = entry.getValue();
                if (list == null || list.isEmpty()) continue;
                CompoundTag pTag = new CompoundTag();
                pTag.putUUID("UUID", entry.getKey());
                long[] packed = new long[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    packed[i] = list.get(i).asLong();
                }
                pTag.putLongArray("Positions", packed);
                playersTag.add(pTag);
            }
            tag.put("Players", playersTag);
            return tag;
        }

        public List<BlockPos> getOrCreateList(UUID uuid) {
            return postersByPlayer.computeIfAbsent(uuid, k -> new ArrayList<>());
        }
    }

    public static WantedPosterSavedData getSavedData(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WantedPosterSavedData::new, WantedPosterSavedData::load),
                SAVED_DATA_KEY
        );
    }

    public static int getDesiredPosterCount(long bounty) {
        if (bounty <= 0L) return 0;
        if (bounty >= 200_000L) return 6;
        if (bounty >= 100_000L) return 5;
        if (bounty >= 50_000L) return 4;
        if (bounty >= 25_000L) return 3;
        if (bounty >= 10_000L) return 2;
        return 1;
    }

    /**
     * Actualiza todos los carteles existentes del jugador en las murallas de la Capital Real
     * y coloca carteles nuevos aleatorios en la muralla si su recompensa requiere mayor visibilidad.
     */
    public static void syncCapitalPostersForPlayer(ServerLevel overworld, ServerPlayer player, long bounty) {
        if (overworld == null || player == null) return;

        WantedPosterSavedData saved = getSavedData(overworld);
        UUID uuid = player.getUUID();
        String playerName = player.getScoreboardName();
        List<BlockPos> positions = saved.getOrCreateList(uuid);

        // 1. Limpiar carteles rotos o inválidos y actualizar la recompensa en los existentes
        Iterator<BlockPos> it = positions.iterator();
        boolean dirty = false;
        while (it.hasNext()) {
            BlockPos pos = it.next();
            overworld.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            BlockState state = overworld.getBlockState(pos);
            if (!state.is(ModBlocks.WANTED_POSTER.get())) {
                it.remove();
                dirty = true;
                continue;
            }
            if (bounty <= 0L) {
                overworld.removeBlock(pos, false);
                it.remove();
                dirty = true;
            } else if (overworld.getBlockEntity(pos) instanceof WantedPosterBlockEntity posterBe) {
                posterBe.setPosterData(uuid, playerName, bounty);
            }
        }

        // 2. Si le faltan carteles en la muralla de la Capital Real, colocar nuevos aleatoriamente
        int desired = getDesiredPosterCount(bounty);
        if (desired > positions.size()) {
            int baseY = CapitalCityManager.resolveCapitalBaseY(overworld);
            RandomSource rand = overworld.getRandom();
            int attempts = 0;
            while (positions.size() < desired && attempts < 45) {
                attempts++;
                boolean placed = tryPlaceRandomWallPoster(overworld, baseY, uuid, playerName, bounty, positions, rand);
                if (placed) {
                    dirty = true;
                }
            }
        }

        if (dirty) {
            saved.setDirty();
        }
    }

    private static boolean tryPlaceRandomWallPoster(ServerLevel overworld, int baseY, UUID uuid,
                                                      String playerName, long bounty,
                                                      List<BlockPos> existingList, RandomSource rand) {
        int centerX = CapitalCityManager.CAPITAL_CENTER_X;
        int centerZ = CapitalCityManager.CAPITAL_CENTER_Z;
        int half = CapitalCityPieces.CITY_HALF_EXTENT;

        // Elegir tramo de muralla (priorizar Sur y lados visibles junto a las puertas)
        Direction wallSide = switch (rand.nextInt(5)) {
            case 0, 1 -> Direction.SOUTH;
            case 2 -> Direction.NORTH;
            case 3 -> Direction.EAST;
            default -> Direction.WEST;
        };

        boolean alongX = (wallSide == Direction.NORTH || wallSide == Direction.SOUTH);
        int fixedCoord = alongX
                ? (wallSide == Direction.NORTH ? centerZ - half : centerZ + half - 1)
                : (wallSide == Direction.WEST ? centerX - half : centerX + half - 1);
        int spanCenter = alongX ? centerX : centerZ;

        // Evitar la apertura central de las puertas (|t| <= 5) y las torres de esquina (|t| >= 84)
        int t = 6 + rand.nextInt(half - 10);
        if (rand.nextBoolean()) t = -t;
        int coord = spanCenter + t;

        // Cara exterior o interior de la muralla (w = +-1 es el bloque sólido de piedra, +-2 es el aire pegado)
        int wSign = rand.nextBoolean() ? 1 : -1;
        int wallX = alongX ? coord : fixedCoord + wSign;
        int wallZ = alongX ? fixedCoord + wSign : coord;
        int airX = alongX ? coord : fixedCoord + (wSign * 2);
        int airZ = alongX ? fixedCoord + (wSign * 2) : coord;

        Direction posterFacing;
        if (alongX) {
            posterFacing = (wSign > 0) ? Direction.SOUTH : Direction.NORTH;
        } else {
            posterFacing = (wSign > 0) ? Direction.EAST : Direction.WEST;
        }

        int y = baseY + 2 + rand.nextInt(2);
        BlockPos wallPos = new BlockPos(wallX, y, wallZ);
        BlockPos posterPos = new BlockPos(airX, y, airZ);

        // Evitar amontonar carteles idénticos del mismo jugador muy juntos
        for (BlockPos existing : existingList) {
            if (existing.distSqr(posterPos) < 25.0D) {
                return false;
            }
        }

        overworld.getChunk(posterPos.getX() >> 4, posterPos.getZ() >> 4);
        overworld.getChunk(wallPos.getX() >> 4, wallPos.getZ() >> 4);

        if (!overworld.getBlockState(wallPos).isSolid()) {
            return false;
        }
        if (!overworld.getBlockState(posterPos).isAir()) {
            return false;
        }
        if (overworld.getBlockState(posterPos).is(ModBlocks.WANTED_POSTER.get())) {
            return false;
        }

        BlockState posterState = ModBlocks.WANTED_POSTER.get().defaultBlockState()
                .setValue(WantedPosterBlock.FACING, posterFacing);
        if (!posterState.canSurvive(overworld, posterPos)) {
            return false;
        }

        if (overworld.setBlock(posterPos, posterState, 3)) {
            if (overworld.getBlockEntity(posterPos) instanceof WantedPosterBlockEntity posterBe) {
                posterBe.setPosterData(uuid, playerName, bounty);
            }
            existingList.add(posterPos);
            TenseiCraftMod.LOGGER.info("Cartel de Se Busca de {} ({} Tencs) colocado en {}", playerName, bounty, posterPos);
            return true;
        }
        return false;
    }
}
