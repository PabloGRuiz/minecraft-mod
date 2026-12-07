package com.pablo.tenseicraft.world.city;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.entities.AdventurerNpcEntity;
import com.pablo.tenseicraft.entities.AliceNpcEntity;
import com.pablo.tenseicraft.entities.CourtMageEntity;
import com.pablo.tenseicraft.entities.ElderWizardNpcEntity;
import com.pablo.tenseicraft.entities.GuildMasterNpcEntity;
import com.pablo.tenseicraft.entities.MeguNpcEntity;
import com.pablo.tenseicraft.entities.ModEntities;
import com.pablo.tenseicraft.entities.RedfoxEntity;
import com.pablo.tenseicraft.entities.SpiritualReaperEntity;
import com.pablo.tenseicraft.entities.TownswomanNpcEntity;
import com.pablo.tenseicraft.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.Set;

/**
 * Administra la Ciudad Capital Inicial centrada en (8, 8) y las Súper Ciudades raras del mundo:
 * - Fuerza el spawn global y del primer ingreso justo a las afueras de la Puerta Sur.
 * - Garantiza que todos los NPCs con nombre (Maestro del Gremio, Hechicero Anciano, Megu, Alice y
 *   Viajero de Tierras Lejanas) aparezcan en sus distritos de la Capital.
 * - Puebla las avenidas y distritos con Aldeanos Adultos, Young Villagers y Aventureros.
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class CapitalCityManager {

    public static final int CAPITAL_CENTER_X = 8;
    public static final int CAPITAL_CENTER_Z = 8;
    private static final String SAVED_DATA_KEY = "tenseicraft_capital_city";

    public static final ResourceKey<Structure> CAPITAL_CITY_KEY = ResourceKey.create(
            Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(TenseiCraftMod.MOD_ID, "capital_city")
    );

    private static final List<VillagerProfession> CAPITAL_PROFESSIONS = List.of(
            VillagerProfession.FARMER,
            VillagerProfession.LIBRARIAN,
            VillagerProfession.ARMORER,
            VillagerProfession.WEAPONSMITH,
            VillagerProfession.CLERIC,
            VillagerProfession.BUTCHER,
            VillagerProfession.CARTOGRAPHER,
            VillagerProfession.MASON,
            VillagerProfession.SHEPHERD,
            VillagerProfession.NONE
    );

    public static class CapitalCityData extends SavedData {
        private int baseY = -1;
        private boolean baseYResolved = false;
        private boolean worldSpawnConfigured = false;

        public CapitalCityData() {}

        public static CapitalCityData load(CompoundTag tag, HolderLookup.Provider provider) {
            CapitalCityData data = new CapitalCityData();
            data.baseY = tag.contains("BaseY") ? tag.getInt("BaseY") : -1;
            boolean hasResolvedFlag = tag.contains("BaseYResolved")
                    ? tag.getBoolean("BaseYResolved")
                    : (tag.contains("BaseY") && data.baseY >= 50);
            data.baseYResolved = hasResolvedFlag && data.baseY >= 32;
            data.worldSpawnConfigured = tag.getBoolean("WorldSpawnConfigured");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putInt("BaseY", this.baseY);
            tag.putBoolean("BaseYResolved", this.baseYResolved);
            tag.putBoolean("WorldSpawnConfigured", this.worldSpawnConfigured);
            return tag;
        }

        public int getBaseY() {
            return baseY;
        }

        public boolean isBaseYResolved() {
            return baseYResolved;
        }

        public void setBaseY(int baseY) {
            this.baseY = baseY;
            this.baseYResolved = true;
            this.setDirty();
        }

        public boolean isWorldSpawnConfigured() {
            return worldSpawnConfigured;
        }

        public void setWorldSpawnConfigured(boolean configured) {
            this.worldSpawnConfigured = configured;
            this.setDirty();
        }
    }

    public static CapitalCityData getSavedData(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CapitalCityData::new, CapitalCityData::load),
                SAVED_DATA_KEY
        );
    }

    public static boolean isInsideInitialCapital(BlockPos pos) {
        if (pos == null) return false;
        return Math.abs(pos.getX() - CAPITAL_CENTER_X) <= CapitalCityPieces.CITY_HALF_EXTENT + 18
                && Math.abs(pos.getZ() - CAPITAL_CENTER_Z) <= CapitalCityPieces.CITY_HALF_EXTENT + 28;
    }

    public static int resolveCapitalBaseY(ServerLevel overworld) {
        CapitalCityData saved = getSavedData(overworld);
        if (saved.isBaseYResolved() && saved.getBaseY() >= overworld.getSeaLevel() - 10) {
            return saved.getBaseY();
        }

        int resolvedY = -1;
        try {
            var structReg = overworld.registryAccess().registry(Registries.STRUCTURE);
            if (structReg.isPresent()) {
                Structure capStruct = structReg.get().get(CAPITAL_CITY_KEY);
                if (capStruct != null) {
                    StructureStart start = overworld.structureManager().getStartForStructure(
                            SectionPos.of(0, 0, 0), capStruct, overworld.getChunk(0, 0));
                    if (start != null && start.isValid() && !start.getPieces().isEmpty()) {
                        for (StructurePiece piece : start.getPieces()) {
                            if (piece instanceof CapitalCityPieces.CityPlotPiece) {
                                resolvedY = piece.getBoundingBox().minY() + 26;
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            TenseiCraftMod.LOGGER.warn("No se pudo inspeccionar baseY de CapitalCity directamente: {}", t.getMessage());
        }

        if (resolvedY <= overworld.getMinBuildHeight() + 5) {
            int seamX = CAPITAL_CENTER_X;
            int seamZ = CAPITAL_CENTER_Z + 10;
            overworld.getChunk(seamX >> 4, seamZ >> 4);
            resolvedY = Math.max(overworld.getSeaLevel() + 2,
                    overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, seamX, seamZ));
        }

        saved.setBaseY(resolvedY);
        TenseiCraftMod.LOGGER.info("Capital Real baseY resuelto: {}", resolvedY);
        if (!saved.isWorldSpawnConfigured()) {
            BlockPos gateSpawn = getSouthGateSpawnPos(overworld, resolvedY);
            overworld.setDefaultSpawnPos(gateSpawn, 180.0F);
            saved.setWorldSpawnConfigured(true);
        }
        return resolvedY;
    }

    public static BlockPos getSouthGateSpawnPos(ServerLevel overworld, int baseY) {
        int gx = CAPITAL_CENTER_X;
        int gz = CAPITAL_CENTER_Z + CapitalCityPieces.SOUTH_SPAWN_OFFSET_Z;
        overworld.getChunk(gx >> 4, gz >> 4);
        int topY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
        int safeY = Math.max(baseY, topY);
        if (Math.abs(topY - baseY) <= 4) {
            safeY = baseY;
        }
        return new BlockPos(gx, safeY, gz);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        if (overworld != null) {
            int baseY = resolveCapitalBaseY(overworld);
            BlockPos spawn = getSouthGateSpawnPos(overworld, baseY);
            overworld.setDefaultSpawnPos(spawn, 180.0F);
            TenseiCraftMod.LOGGER.info("Capital Real inicial configurada (baseY={}, Puerta Sur={})", baseY, spawn);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel overworld = player.getServer().overworld();
        if (overworld == null) return;

        PlayerRpgData rpgData = player.getData(ModAttachments.PLAYER_RPG_DATA);
        if (rpgData == null || rpgData.hasSpawnedAtCapital()) {
            return;
        }

        int baseY = resolveCapitalBaseY(overworld);
        BlockPos gatePos = getSouthGateSpawnPos(overworld, baseY);
        overworld.getChunk(gatePos.getX() >> 4, gatePos.getZ() >> 4);
        overworld.getChunk(CAPITAL_CENTER_X >> 4, (CAPITAL_CENTER_Z + CapitalCityPieces.CITY_HALF_EXTENT) >> 4);

        player.teleportTo(overworld, gatePos.getX() + 0.5D, gatePos.getY() + 0.1D, gatePos.getZ() + 0.5D,
                Set.of(), 180.0F, 0.0F);
        player.resetFallDistance();
        player.setRespawnPosition(Level.OVERWORLD, gatePos, 180.0F, true, false);

        rpgData.setHasSpawnedAtCapital(true);
        ModNetworking.syncToPlayer(player);

        // Pre-generar inmediatamente los NPCs con nombre + población inicial alrededor de los distritos
        int initialSpawned = ensureCapitalNpcs(overworld, true);
        TenseiCraftMod.LOGGER.info("Capital Real inicial poblada al ingresar {}: {} NPCs generados (baseY={})",
                player.getName().getString(), initialSpawned, baseY);

        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.header"));
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.intro"));
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.district_guild"));
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.district_arcane"));
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.district_artisan"));
        player.sendSystemMessage(Component.translatable("tenseicraft.capital.welcome.district_shadow"));
        player.sendSystemMessage(Component.empty());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        if (overworld == null) return;
        long gameTime = overworld.getGameTime();

        // Cada segundo (20 ticks): poblar suavemente la Capital Real si hay alguien cerca
        if (gameTime % 20L == 0L) {
            boolean anyoneNearCapital = false;
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (player.level().dimension().equals(Level.OVERWORLD)) {
                    double dx = player.getX() - CAPITAL_CENTER_X;
                    double dz = player.getZ() - CAPITAL_CENTER_Z;
                    if ((dx * dx + dz * dz) <= 210.0D * 210.0D) {
                        anyoneNearCapital = true;
                        break;
                    }
                }
            }
            if (anyoneNearCapital) {
                ensureCapitalNpcs(overworld, false);
            }
        }

        // Cada 3 segundos (60 ticks): poblar también cualquier otra Súper Ciudad rara que visite el jugador
        if (gameTime % 60L == 0L) {
            var structReg = overworld.registryAccess().registry(Registries.STRUCTURE);
            Structure capStruct = structReg.map(r -> r.get(CAPITAL_CITY_KEY)).orElse(null);
            if (capStruct != null) {
                for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                    if (!player.level().dimension().equals(Level.OVERWORLD)) continue;
                    BlockPos pos = player.blockPosition();
                    if (isInsideInitialCapital(pos)) continue;

                    StructureStart start = overworld.structureManager().getStructureAt(pos, capStruct);
                    if (start != null && start.isValid() && !start.getPieces().isEmpty()) {
                        int cityBaseY = pos.getY();
                        for (StructurePiece piece : start.getPieces()) {
                            if (piece instanceof CapitalCityPieces.CityPlotPiece) {
                                cityBaseY = piece.getBoundingBox().minY() + 26;
                                break;
                            }
                        }
                        BoundingBox fullBox = start.getBoundingBox();
                        BlockPos approxCenter = fullBox.getCenter();
                        populateSuperCity(overworld, approxCenter.getX(), cityBaseY, approxCenter.getZ(), false, false);
                    }
                }
            }
        }
    }

    public static int ensureCapitalNpcs(ServerLevel overworld) {
        return ensureCapitalNpcs(overworld, false);
    }

    public static int ensureCapitalNpcs(ServerLevel overworld, boolean forceLoadLandmarks) {
        int baseY = resolveCapitalBaseY(overworld);
        return populateSuperCity(overworld, CAPITAL_CENTER_X, baseY, CAPITAL_CENTER_Z, true, forceLoadLandmarks);
    }

    /**
     * Pobla una Súper Ciudad (Capital Inicial o Súper Ciudad rara) sobre sus calles y plazas despejadas.
     */
    private static int populateSuperCity(ServerLevel overworld, int centerX, int baseY, int centerZ,
                                         boolean isInitialCapital, boolean forceLoadLandmarks) {
        AABB cityBounds = new AABB(
                centerX - CapitalCityPieces.CITY_HALF_EXTENT - 24, baseY - 24, centerZ - CapitalCityPieces.CITY_HALF_EXTENT - 24,
                centerX + CapitalCityPieces.CITY_HALF_EXTENT + 24, baseY + 42, centerZ + CapitalCityPieces.CITY_HALF_EXTENT + 24
        );

        int spawned = 0;

        // 1. Maestro del Gremio -> Avenida Norte frente a la Casa del Gremio
        int guildX = centerX;
        int guildZ = centerZ - 10;
        if ((forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(guildX, baseY, guildZ)))
                && overworld.getEntitiesOfClass(GuildMasterNpcEntity.class, cityBounds).isEmpty()) {
            if (spawnOnAvenue(overworld, ModEntities.GUILD_MASTER.get(), guildX, baseY, guildZ, forceLoadLandmarks) != null) {
                spawned++;
            }
        }

        if (isInitialCapital) {
            // 2. Hechicero Anciano -> Calle del Distrito Arcano frente a la Torre del Mago (-2, -2)
            int wizardX = centerX - 40;
            int wizardZ = centerZ - 30;
            if ((forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(wizardX, baseY, wizardZ)))
                    && overworld.getEntitiesOfClass(ElderWizardNpcEntity.class, cityBounds).isEmpty()) {
                if (spawnOnAvenue(overworld, ModEntities.ELDER_WIZARD.get(), wizardX, baseY, wizardZ, forceLoadLandmarks) != null) {
                    spawned++;
                }
            }

            // 3. Megu la Artesana -> Calle del Distrito Artesanal frente a la Herrería (+2, -2)
            int meguX = centerX + 40;
            int meguZ = centerZ - 30;
            if ((forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(meguX, baseY, meguZ)))
                    && overworld.getEntitiesOfClass(MeguNpcEntity.class, cityBounds).isEmpty()) {
                if (spawnOnAvenue(overworld, ModEntities.MEGU.get(), meguX, baseY, meguZ, forceLoadLandmarks) != null) {
                    spawned++;
                }
            }

            // 4. Alice -> Calle del Distrito de las Sombras frente al Santuario (-2, +2), permanente
            int aliceX = centerX - 40;
            int aliceZ = centerZ + 50;
            if (forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(aliceX, baseY, aliceZ))) {
                List<AliceNpcEntity> existingAlices = overworld.getEntitiesOfClass(AliceNpcEntity.class, cityBounds);
                if (existingAlices.isEmpty()) {
                    AliceNpcEntity alice = spawnOnAvenue(overworld, ModEntities.ALICE.get(), aliceX, baseY, aliceZ, forceLoadLandmarks);
                    if (alice != null) {
                        alice.setDespawnDelay(0);
                        spawned++;
                    }
                } else {
                    for (AliceNpcEntity alice : existingAlices) {
                        if (alice.isVisiting()) {
                            alice.setDespawnDelay(0);
                        }
                    }
                }
            }

            // 5. Viajero de Tierras Lejanas -> Calle del Distrito de las Sombras frente a la Taberna (-1, +2)
            int travelerX = centerX - 20;
            int travelerZ = centerZ + 50;
            if ((forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(travelerX, baseY, travelerZ)))
                    && overworld.getEntitiesOfClass(RedfoxEntity.class, cityBounds).isEmpty()) {
                if (spawnOnAvenue(overworld, ModEntities.REDFOX.get(), travelerX, baseY, travelerZ, forceLoadLandmarks) != null) {
                    spawned++;
                }
            }

            // 5b. Viajero de Mundos ("???") -> Recibiendo cerca de la Puerta Sur / Spawn de la Capital Real
            BlockPos gateSpawn = getSouthGateSpawnPos(overworld, baseY);
            int wtX = gateSpawn.getX() + 3;
            int wtZ = gateSpawn.getZ() - 4;
            AABB entranceBounds = cityBounds.inflate(24.0D);
            if ((forceLoadLandmarks || overworld.isPositionEntityTicking(new BlockPos(wtX, baseY, wtZ)))
                    && overworld.getEntitiesOfClass(com.pablo.tenseicraft.entities.WorldTravelerNpcEntity.class, entranceBounds).isEmpty()) {
                com.pablo.tenseicraft.entities.WorldTravelerNpcEntity wt =
                        spawnOnAvenue(overworld, ModEntities.WORLD_TRAVELER.get(), wtX, baseY, wtZ, forceLoadLandmarks);
                if (wt != null) {
                    wt.setHomePos(wt.blockPosition());
                    spawned++;
                }
            }
        }

        // 6. Población ciudadana distribuida por las avenidas de la ciudad:
        //    - Aldeanos vanilla (adultos con profesión)
        //    - Young Villagers (7 variantes de aspecto de jugador)
        //    - Aventureros patrullando calles y puertas
        int targetVillagers = isInitialCapital ? 28 : 16;
        int targetYoungVillagers = isInitialCapital ? 18 : 12;
        int targetAdventurers = isInitialCapital ? 10 : 6;
        int maxSpawnsThisPulse = forceLoadLandmarks ? 12 : (isInitialCapital ? 5 : 4);
        int batchCount = 0;

        int existingVillagers = overworld.getEntitiesOfClass(Villager.class, cityBounds).size();
        int existingYoung = overworld.getEntitiesOfClass(TownswomanNpcEntity.class, cityBounds).size();
        int existingAdvs = (int) overworld.getEntitiesOfClass(AdventurerNpcEntity.class, cityBounds)
                .stream().filter(a -> !a.isGateGuard()).count();

        RandomSource rand = overworld.getRandom();
        while (batchCount < maxSpawnsThisPulse) {
            boolean needVillager = existingVillagers < targetVillagers;
            boolean needYoung = existingYoung < targetYoungVillagers;
            boolean needAdv = existingAdvs < targetAdventurers;
            if (!needVillager && !needYoung && !needAdv) {
                break;
            }

            BlockPos streetSpot = pickOpenAvenueSpot(overworld, centerX, baseY, centerZ, rand, forceLoadLandmarks);
            if (streetSpot == null) {
                break;
            }

            if (needVillager && (existingVillagers <= existingYoung || (!needYoung && !needAdv))) {
                Villager villager = EntityType.VILLAGER.create(overworld);
                if (villager != null) {
                    villager.moveTo(streetSpot.getX() + 0.5D, streetSpot.getY(), streetSpot.getZ() + 0.5D,
                            rand.nextFloat() * 360.0F, 0.0F);
                    villager.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(streetSpot), MobSpawnType.EVENT, null);
                    VillagerProfession prof = CAPITAL_PROFESSIONS.get(rand.nextInt(CAPITAL_PROFESSIONS.size()));
                    villager.setVillagerData(villager.getVillagerData().setProfession(prof));
                    villager.setPersistenceRequired();
                    overworld.addFreshEntity(villager);
                    existingVillagers++;
                    spawned++;
                    batchCount++;
                    continue;
                }
            }

            if (needYoung) {
                TownswomanNpcEntity young = ModEntities.TOWNSWOMAN_NPC.get().create(overworld);
                if (young != null) {
                    young.moveTo(streetSpot.getX() + 0.5D, streetSpot.getY(), streetSpot.getZ() + 0.5D,
                            rand.nextFloat() * 360.0F, 0.0F);
                    young.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(streetSpot), MobSpawnType.EVENT, null);
                    young.setPersistenceRequired();
                    overworld.addFreshEntity(young);
                    existingYoung++;
                    spawned++;
                    batchCount++;
                    continue;
                }
            }

            if (needAdv) {
                AdventurerNpcEntity adv = ModEntities.ADVENTURER_NPC.get().create(overworld);
                if (adv != null) {
                    adv.moveTo(streetSpot.getX() + 0.5D, streetSpot.getY(), streetSpot.getZ() + 0.5D,
                            rand.nextFloat() * 360.0F, 0.0F);
                    adv.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(streetSpot), MobSpawnType.EVENT, null);
                    adv.setPersistenceRequired();
                    overworld.addFreshEntity(adv);
                    existingAdvs++;
                    spawned++;
                    batchCount++;
                    continue;
                }
            }

            break;
        }

        // 7. Guardianes de las 4 Puertas de la Ciudad (2 aventureros veteranos apostados por puerta)
        spawned += ensureGateGuardians(overworld, centerX, baseY, centerZ, rand, forceLoadLandmarks);

        // 8. Patrulleros de distrito: Magos de la Corte (Distrito Arcano) y Segadores Espirituales (Distrito de las Sombras)
        spawned += ensureDistrictPatrollers(overworld, centerX, baseY, centerZ, cityBounds, rand, isInitialCapital, forceLoadLandmarks);

        return spawned;
    }

    private static int ensureGateGuardians(ServerLevel overworld, int centerX, int baseY, int centerZ,
                                           RandomSource rand, boolean forceLoad) {
        int spawned = 0;
        int gateDist = CapitalCityPieces.CITY_HALF_EXTENT + 2;
        String[] gateKeys = {"south", "north", "east", "west"};
        int[][] gateCenters = {
                {centerX, centerZ + gateDist, 0},       // south: offsets along X
                {centerX, centerZ - gateDist, 0},       // north: offsets along X
                {centerX + gateDist, centerZ, 1},       // east:  offsets along Z
                {centerX - gateDist, centerZ, 1}        // west:  offsets along Z
        };
        float[] gateYaws = {0.0F, 180.0F, 90.0F, -90.0F};

        for (int g = 0; g < gateKeys.length; g++) {
            int gx = gateCenters[g][0];
            int gz = gateCenters[g][1];
            boolean offsetAlongZ = gateCenters[g][2] == 1;
            if (!forceLoad && !overworld.isPositionEntityTicking(new BlockPos(gx, baseY, gz))) {
                continue;
            }
            AABB gateBox = new AABB(gx - 12, baseY - 12, gz - 12, gx + 12, baseY + 18, gz + 12);
            int existingGuards = (int) overworld.getEntitiesOfClass(AdventurerNpcEntity.class, gateBox)
                    .stream().filter(AdventurerNpcEntity::isGateGuard).count();
            int[] sideOffsets = {-3, 3};
            for (int sideIdx = 0; sideIdx < sideOffsets.length && existingGuards < 2; sideIdx++) {
                int px = gx + (offsetAlongZ ? 0 : sideOffsets[sideIdx]);
                int pz = gz + (offsetAlongZ ? sideOffsets[sideIdx] : 0);
                if (forceLoad) {
                    overworld.getChunk(px >> 4, pz >> 4);
                } else if (!overworld.hasChunk(px >> 4, pz >> 4)) {
                    continue;
                }
                BlockPos safePost = findSafeAvenueSpot(overworld, px, baseY, pz, forceLoad);
                if (safePost == null) continue;
                AdventurerNpcEntity guard = ModEntities.ADVENTURER_NPC.get().create(overworld);
                if (guard != null) {
                    guard.moveTo(safePost.getX() + 0.5D, safePost.getY(), safePost.getZ() + 0.5D, gateYaws[g], 0.0F);
                    guard.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(safePost), MobSpawnType.EVENT, null);
                    guard.configureAsGateGuard(safePost, gateKeys[g],
                            rand.nextBoolean() ? com.pablo.tenseicraft.data.AdventurerRank.B : com.pablo.tenseicraft.data.AdventurerRank.C);
                    overworld.addFreshEntity(guard);
                    existingGuards++;
                    spawned++;
                }
            }
        }
        return spawned;
    }

    private static int ensureDistrictPatrollers(ServerLevel overworld, int centerX, int baseY, int centerZ,
                                                AABB cityBounds, RandomSource rand,
                                                boolean isInitialCapital, boolean forceLoad) {
        int spawned = 0;
        int targetMages = isInitialCapital ? 4 : 2;
        int targetReapers = isInitialCapital ? 4 : 2;

        int existingMages = overworld.getEntitiesOfClass(CourtMageEntity.class, cityBounds).size();
        int existingReapers = overworld.getEntitiesOfClass(SpiritualReaperEntity.class, cityBounds).size();

        int maxPerPulse = forceLoad ? 4 : 2;
        int count = 0;

        while (existingMages < targetMages && count < maxPerPulse) {
            int tx = (centerX - 40) + rand.nextIntBetweenInclusive(-20, 20);
            int tz = (centerZ - 40) + rand.nextIntBetweenInclusive(-20, 20);
            if (!forceLoad && !overworld.isPositionEntityTicking(new BlockPos(tx, baseY, tz))) {
                break;
            }
            CourtMageEntity mage = spawnOnAvenue(overworld, ModEntities.COURT_MAGE.get(), tx, baseY, tz, forceLoad);
            if (mage != null) {
                existingMages++;
                spawned++;
                count++;
            } else {
                break;
            }
        }

        while (existingReapers < targetReapers && count < maxPerPulse) {
            int tx = (centerX - 40) + rand.nextIntBetweenInclusive(-20, 20);
            int tz = (centerZ + 40) + rand.nextIntBetweenInclusive(-20, 20);
            if (!forceLoad && !overworld.isPositionEntityTicking(new BlockPos(tx, baseY, tz))) {
                break;
            }
            SpiritualReaperEntity reaper = spawnOnAvenue(overworld, ModEntities.SPIRITUAL_REAPER.get(), tx, baseY, tz, forceLoad);
            if (reaper != null) {
                existingReapers++;
                spawned++;
                count++;
            } else {
                break;
            }
        }
        return spawned;
    }

    private static BlockPos pickOpenAvenueSpot(ServerLevel level, int centerX, int baseY, int centerZ,
                                               RandomSource rand, boolean forceLoad) {
        // Las costuras entre celdas de 20x20 están en offset {-70, -50, -30, -10, +10, +30, +50, +70},
        // formando avenidas despejadas de 4 bloques de ancho en toda la ciudad.
        for (int attempt = 0; attempt < 24; attempt++) {
            int seamIdx = rand.nextIntBetweenInclusive(-3, 4);
            int seamOffset = seamIdx * CapitalCityPieces.CELL_SIZE - 10;
            int alongOffset = rand.nextIntBetweenInclusive(-75, 75);
            int sx;
            int sz;
            if (rand.nextBoolean()) {
                sx = centerX + seamOffset + rand.nextIntBetweenInclusive(-1, 1);
                sz = centerZ + alongOffset;
            } else {
                sx = centerX + alongOffset;
                sz = centerZ + seamOffset + rand.nextIntBetweenInclusive(-1, 1);
            }

            if (forceLoad) {
                level.getChunk(sx >> 4, sz >> 4);
            } else if (!level.isPositionEntityTicking(new BlockPos(sx, baseY, sz))) {
                continue;
            }

            BlockPos valid = testWalkableColumn(level, sx, baseY, sz);
            if (valid != null) {
                return valid;
            }
        }
        return null;
    }

    private static <T extends Mob> T spawnOnAvenue(ServerLevel level, EntityType<T> type,
                                                   int targetX, int baseY, int targetZ, boolean forceLoad) {
        if (forceLoad) {
            level.getChunk(targetX >> 4, targetZ >> 4);
        } else if (!level.hasChunk(targetX >> 4, targetZ >> 4)) {
            return null;
        }

        BlockPos safePos = findSafeAvenueSpot(level, targetX, baseY, targetZ, forceLoad);
        if (safePos == null) {
            return null;
        }
        T entity = type.create(level);
        if (entity == null) {
            return null;
        }
        entity.moveTo(safePos.getX() + 0.5D, safePos.getY(), safePos.getZ() + 0.5D,
                level.getRandom().nextFloat() * 360.0F, 0.0F);
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(safePos), MobSpawnType.EVENT, null);
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
        return entity;
    }

    private static BlockPos findSafeAvenueSpot(ServerLevel level, int cx, int baseY, int cz, boolean forceLoad) {
        int[][] offsets = {
                {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1},
                {2, 0}, {-2, 0}, {0, 2}, {0, -2},
                {4, 0}, {-4, 0}, {0, 4}, {0, -4},
                {6, 2}, {-6, 2}, {2, 6}, {-2, -6}
        };
        for (int[] off : offsets) {
            int x = cx + off[0];
            int z = cz + off[1];
            if (forceLoad) {
                level.getChunk(x >> 4, z >> 4);
            } else if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos cand = testWalkableColumn(level, x, baseY, z);
            if (cand != null) {
                return cand;
            }
        }
        return null;
    }

    private static BlockPos testWalkableColumn(ServerLevel level, int x, int baseY, int z) {
        BlockPos base = new BlockPos(x, baseY, z);
        if (!level.hasChunkAt(base)) return null;
        for (int dy = -3; dy <= 6; dy++) {
            BlockPos feet = base.above(dy);
            if (isWalkableSpot(level, feet)) {
                return feet;
            }
        }
        int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(surfY - baseY) <= 16) {
            BlockPos surfFeet = new BlockPos(x, surfY, z);
            if (isWalkableSpot(level, surfFeet)) {
                return surfFeet;
            }
            BlockPos surfAbove = surfFeet.above();
            if (isWalkableSpot(level, surfAbove)) {
                return surfAbove;
            }
        }
        return null;
    }

    private static boolean isWalkableSpot(ServerLevel level, BlockPos feet) {
        BlockState ground = level.getBlockState(feet.below());
        BlockState s1 = level.getBlockState(feet);
        BlockState s2 = level.getBlockState(feet.above());
        return ground.blocksMotion() && ground.getFluidState().isEmpty()
                && (s1.isAir() || s1.getCollisionShape(level, feet).isEmpty()) && s1.getFluidState().isEmpty()
                && (s2.isAir() || s2.getCollisionShape(level, feet.above()).isEmpty()) && s2.getFluidState().isEmpty();
    }

    public static boolean teleportToDistrict(ServerPlayer player, String target) {
        ServerLevel overworld = player.getServer().overworld();
        int baseY = resolveCapitalBaseY(overworld);
        BlockPos dest = switch (target.toLowerCase(java.util.Locale.ROOT)) {
            case "gate", "puerta" -> getSouthGateSpawnPos(overworld, baseY);
            case "center", "centro" -> new BlockPos(CAPITAL_CENTER_X, baseY, CAPITAL_CENTER_Z + 10);
            case "guild", "gremio" -> new BlockPos(CAPITAL_CENTER_X, baseY, CAPITAL_CENTER_Z - 10);
            case "arcane", "arcano", "mago" -> new BlockPos(CAPITAL_CENTER_X - 40, baseY, CAPITAL_CENTER_Z - 30);
            case "artisan", "artesanal", "megu" -> new BlockPos(CAPITAL_CENTER_X + 40, baseY, CAPITAL_CENTER_Z - 30);
            case "shadow", "sombras", "alice", "viajero" -> new BlockPos(CAPITAL_CENTER_X - 30, baseY, CAPITAL_CENTER_Z + 50);
            default -> null;
        };
        if (dest == null) return false;
        overworld.getChunk(dest.getX() >> 4, dest.getZ() >> 4);
        BlockPos safe = testWalkableColumn(overworld, dest.getX(), dest.getY(), dest.getZ());
        if (safe == null) safe = dest;
        float yaw = "gate".equalsIgnoreCase(target) || "puerta".equalsIgnoreCase(target) ? 180.0F : 0.0F;
        player.teleportTo(overworld, safe.getX() + 0.5D, safe.getY() + 0.1D, safe.getZ() + 0.5D, Set.of(), yaw, 0.0F);
        player.resetFallDistance();
        return true;
    }
}
