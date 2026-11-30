package com.pablo.tenseicraft.world.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.Optional;

/**
 * Piezas modulares de worldgen para la Súper Ciudad Amurallada (Estilo Lost Cities + CTOV):
 * - CityPlotPiece: Parcelas de 20x20 (o 40x20 para Casa del Gremio) con avenidas pavimentadas, cimientos y edificios CTOV.
 * - CityWallPiece: Muralla perimetral de piedra de 180x180 con almenas, torres de esquina y 4 puertas cardinales.
 * - CityApproachPiece: Calzada Sur (Camino Real) exterior donde aparece el jugador mirando a la Puerta Sur.
 */
public final class CapitalCityPieces {

    public static final int CELL_SIZE = 20;
    public static final int GRID_HALF = 4; // -4..4 = 9x9 = 180x180 bloques
    public static final int CITY_HALF_EXTENT = (GRID_HALF * CELL_SIZE) + (CELL_SIZE / 2); // 90 bloques desde centro
    public static final int SOUTH_SPAWN_OFFSET_Z = CITY_HALF_EXTENT + 14; // 104 bloques al sur del centro

    private static final List<String> HOUSE_SMALL = List.of(
            "ctov:village/plains/house/small_1",
            "ctov:village/plains/house/small_2",
            "ctov:village/plains/house/small_3",
            "ctov:village/plains/house/small_4",
            "ctov:village/plains/house/small_5"
    );
    private static final List<String> HOUSE_MED_BIG = List.of(
            "ctov:village/plains/house/med_1",
            "ctov:village/plains/house/med_2",
            "ctov:village/plains/house/big_1",
            "ctov:village/plains/house/big_2"
    );
    private static final List<String> ARCANE_BUILDINGS = List.of(
            "ctov:village/plains/jobsite/library",
            "ctov:village/plains/jobsite/chemist",
            "ctov:village/plains/jobsite/cartography",
            "ctov:village/plains/jobsite/scriber",
            "ctov:village/plains/jobsite/priest_tower",
            "ctov:village/plains/house/big_1",
            "ctov:village/plains/house/med_2"
    );
    private static final List<String> ARTISAN_BUILDINGS = List.of(
            "ctov:village/plains/jobsite/mason",
            "ctov:village/plains/jobsite/bakery",
            "ctov:village/plains/jobsite/butcher",
            "ctov:village/plains/jobsite/woodworker",
            "ctov:village/plains/jobsite/shepherd",
            "ctov:village/plains/jobsite/warehouse",
            "ctov:village/plains/house/med_1"
    );
    private static final List<String> SHADOW_BUILDINGS = List.of(
            "ctov:village/plains/jobsite/occultist",
            "ctov:village/plains/jobsite/alchemist",
            "ctov:village/plains/jobsite/cartography",
            "ctov:village/plains/house/small_1",
            "ctov:village/plains/house/small_3",
            "ctov:village/plains/house/small_4",
            "ctov:village/plains/house/small_5"
    );

    private CapitalCityPieces() {}

    public static void assembleCity(StructurePiecesBuilder builder, RandomSource rand,
                                    int centerX, int baseY, int centerZ, boolean isInitialCapital) {
        int halfCell = CELL_SIZE / 2;

        // 1. Generar la cuadrícula de 9x9 parcelas (omitiendo (1, -1) que se fusiona con (0, -1) para guild_house de 32 bloques)
        for (int gz = -GRID_HALF; gz <= GRID_HALF; gz++) {
            for (int gx = -GRID_HALF; gx <= GRID_HALF; gx++) {
                if (gx == 1 && gz == -1) {
                    continue; // Ocupada por el solar doble de la Casa del Gremio
                }

                boolean isGuildDouble = (gx == 0 && gz == -1);
                int minX = centerX + gx * CELL_SIZE - halfCell;
                int minZ = centerZ + gz * CELL_SIZE - halfCell;
                int maxX = isGuildDouble ? (minX + CELL_SIZE * 2 - 1) : (minX + CELL_SIZE - 1);
                int maxZ = minZ + CELL_SIZE - 1;

                CityDistrict district = CityDistrict.fromRelativeCell(gx, gz);
                String templateId = pickTemplateForCell(gx, gz, district, rand);
                Rotation rot = pickRotationForCell(gx, gz, isGuildDouble, rand);

                BoundingBox box = new BoundingBox(minX, baseY - 26, minZ, maxX, baseY + 34, maxZ);
                builder.addPiece(new CityPlotPiece(box, baseY, gx, gz, district.ordinal(), templateId, rot.ordinal(), isGuildDouble));
            }
        }

        // 2. Generar los 4 tramos de la Muralla Perimetral (con puertas cardinales y torres en las esquinas)
        int minWallX = centerX - CITY_HALF_EXTENT;
        int maxWallX = centerX + CITY_HALF_EXTENT - 1;
        int minWallZ = centerZ - CITY_HALF_EXTENT;
        int maxWallZ = centerZ + CITY_HALF_EXTENT - 1;

        builder.addPiece(new CityWallPiece(
                new BoundingBox(minWallX - 3, baseY - 26, minWallZ - 3, maxWallX + 3, baseY + 18, minWallZ + 3),
                baseY, centerX, centerZ, Direction.NORTH.get2DDataValue()));
        builder.addPiece(new CityWallPiece(
                new BoundingBox(minWallX - 3, baseY - 26, maxWallZ - 3, maxWallX + 3, baseY + 18, maxWallZ + 3),
                baseY, centerX, centerZ, Direction.SOUTH.get2DDataValue()));
        builder.addPiece(new CityWallPiece(
                new BoundingBox(minWallX - 3, baseY - 26, minWallZ - 3, minWallX + 3, baseY + 18, maxWallZ + 3),
                baseY, centerX, centerZ, Direction.WEST.get2DDataValue()));
        builder.addPiece(new CityWallPiece(
                new BoundingBox(maxWallX - 3, baseY - 26, minWallZ - 3, maxWallX + 3, baseY + 18, maxWallZ + 3),
                baseY, centerX, centerZ, Direction.EAST.get2DDataValue()));

        // 3. Calzada exterior Sur ("Camino Real" donde aparece el jugador)
        int appMinX = centerX - 6;
        int appMaxX = centerX + 6;
        int appMinZ = maxWallZ + 1;
        int appMaxZ = centerZ + CITY_HALF_EXTENT + 26;
        builder.addPiece(new CityApproachPiece(
                new BoundingBox(appMinX, baseY - 26, appMinZ, appMaxX, baseY + 12, appMaxZ),
                baseY, centerX, centerZ));
    }

    private static String pickTemplateForCell(int gx, int gz, CityDistrict district, RandomSource rand) {
        // Plazas y edificios icónicos fijos
        if (gx == 0 && gz == 0) return "ctov:village/plains/town_center";
        if (gx == 0 && gz == -1) return "tenseicraft:guild_house";
        if (gx == -1 && gz == -1) return "ctov:village/plains/jobsite/barracks";
        if (gx == -1 && gz == 0) return "ctov:village/plains/jobsite/tavern";
        if (gx == 1 && gz == 0) return "ctov:village/plains/jobsite/sanctuary";
        if (gx == 0 && gz == 1) return "ctov:village/plains/deco/goddess_statue";
        if (gx == -1 && gz == 1) return "ctov:village/plains/house/big_1";
        if (gx == 1 && gz == 1) return "ctov:village/plains/house/med_1";

        // Landmarks de cada distrito donde habitan los NPCs con nombre
        if (gx == -2 && gz == -2) return "ctov:village/plains/jobsite/wizard_tower"; // Hechicero Anciano
        if (gx == 2 && gz == -2) return "ctov:village/plains/jobsite/smith";        // Megu la Artesana
        if (gx == -2 && gz == 2) return "ctov:village/plains/jobsite/sanctuary";     // Alice
        if (gx == -1 && gz == 2) return "ctov:village/plains/jobsite/tavern";        // Viajero de Tierras Lejanas

        // Decoraciones puntuales y granjas en bordes
        if (gx == 3 && gz == 3) return "ctov:village/plains/jobsite/windmill";
        if (gx == 2 && gz == 3) return "ctov:village/plains/jobsite/farm";
        if (gx == 3 && gz == 2) return "ctov:village/plains/decos/well";

        return switch (district) {
            case ARCANE_COURT -> ARCANE_BUILDINGS.get(rand.nextInt(ARCANE_BUILDINGS.size()));
            case ARTISAN_MARKET -> ARTISAN_BUILDINGS.get(rand.nextInt(ARTISAN_BUILDINGS.size()));
            case SHADOW_QUARTER -> SHADOW_BUILDINGS.get(rand.nextInt(SHADOW_BUILDINGS.size()));
            case RESIDENTIAL -> rand.nextBoolean()
                    ? HOUSE_MED_BIG.get(rand.nextInt(HOUSE_MED_BIG.size()))
                    : HOUSE_SMALL.get(rand.nextInt(HOUSE_SMALL.size()));
            default -> HOUSE_MED_BIG.get(rand.nextInt(HOUSE_MED_BIG.size()));
        };
    }

    private static Rotation pickRotationForCell(int gx, int gz, boolean isGuildDouble, RandomSource rand) {
        if (isGuildDouble || (gx == 0 && gz == 0)) {
            return Rotation.NONE;
        }
        return Rotation.values()[rand.nextInt(4)];
    }

    // -------------------------------------------------------------------------
    // Helpers compartidos para terreno, cimientos y limpieza segura dentro de chunkBox
    // -------------------------------------------------------------------------
    private static void fillColumnFoundation(WorldGenLevel level, BoundingBox chunkBox, int x, int startY, int z,
                                             BlockState filler, BlockState deepFiller) {
        if (!chunkBox.isInside(x, startY, z)) return;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, startY, z);
        int minWorldY = Math.max(level.getMinBuildHeight() + 1, startY - 24);
        for (int y = startY; y >= minWorldY; y--) {
            cursor.setY(y);
            BlockState existing = level.getBlockState(cursor);
            if (!existing.isAir() && existing.getFluidState().isEmpty() && existing.blocksMotion()
                    && !existing.is(Blocks.GRASS_BLOCK) && !existing.is(Blocks.SHORT_GRASS)
                    && !existing.is(Blocks.OAK_LEAVES) && y < startY - 1) {
                break;
            }
            BlockState toPlace = (y >= startY - 2) ? filler : deepFiller;
            level.setBlock(cursor, toPlace, 2);
        }
    }

    private static void clearColumnAbove(WorldGenLevel level, BoundingBox chunkBox, int x, int fromY, int toY, int z) {
        if (x < chunkBox.minX() || x > chunkBox.maxX() || z < chunkBox.minZ() || z > chunkBox.maxZ()) {
            return;
        }
        int minY = Math.max(fromY, chunkBox.minY());
        int maxY = Math.min(toY, chunkBox.maxY());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, minY, z);
        for (int y = minY; y <= maxY; y++) {
            cursor.setY(y);
            if (!level.getBlockState(cursor).isAir()) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static void placeLampPost(WorldGenLevel level, BoundingBox chunkBox, int x, int baseY, int z, boolean soul) {
        if (x < chunkBox.minX() || x > chunkBox.maxX() || z < chunkBox.minZ() || z > chunkBox.maxZ()) return;
        setIfInside(level, chunkBox, x, baseY, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        setIfInside(level, chunkBox, x, baseY + 1, z, Blocks.OAK_FENCE.defaultBlockState());
        setIfInside(level, chunkBox, x, baseY + 2, z, Blocks.OAK_FENCE.defaultBlockState());
        BlockState lantern = (soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState()
                .setValue(LanternBlock.HANGING, false);
        setIfInside(level, chunkBox, x, baseY + 3, z, lantern);
    }

    private static void setIfInside(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        if (box.isInside(x, y, z)) {
            level.setBlock(new BlockPos(x, y, z), state, 2);
        }
    }

    // =========================================================================
    // 1. PIEZA DE PARCELA + AVENIDA + EDIFICIO CTOV / GUILD HOUSE
    // =========================================================================
    public static class CityPlotPiece extends StructurePiece {

        private final int baseY;
        private final int gx;
        private final int gz;
        private final int districtOrdinal;
        private final String templateId;
        private final int rotationOrdinal;
        private final boolean doubleGuildPlot;

        public CityPlotPiece(BoundingBox box, int baseY, int gx, int gz, int districtOrdinal,
                             String templateId, int rotationOrdinal, boolean doubleGuildPlot) {
            super(ModStructures.CITY_PLOT_PIECE.get(), 0, box);
            this.baseY = baseY;
            this.gx = gx;
            this.gz = gz;
            this.districtOrdinal = districtOrdinal;
            this.templateId = templateId;
            this.rotationOrdinal = rotationOrdinal;
            this.doubleGuildPlot = doubleGuildPlot;
        }

        public CityPlotPiece(CompoundTag tag) {
            super(ModStructures.CITY_PLOT_PIECE.get(), tag);
            this.baseY = tag.getInt("BaseY");
            this.gx = tag.getInt("Gx");
            this.gz = tag.getInt("Gz");
            this.districtOrdinal = tag.getInt("District");
            this.templateId = tag.getString("Template");
            this.rotationOrdinal = tag.getInt("Rot");
            this.doubleGuildPlot = tag.getBoolean("DoubleGuild");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("BaseY", this.baseY);
            tag.putInt("Gx", this.gx);
            tag.putInt("Gz", this.gz);
            tag.putInt("District", this.districtOrdinal);
            tag.putString("Template", this.templateId);
            tag.putInt("Rot", this.rotationOrdinal);
            tag.putBoolean("DoubleGuild", this.doubleGuildPlot);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            BoundingBox plot = this.boundingBox;
            CityDistrict district = CityDistrict.values()[Math.max(0, Math.min(CityDistrict.values().length - 1, this.districtOrdinal))];

            BlockState roadBlock = switch (district) {
                case GUILD_CENTER -> Blocks.STONE_BRICKS.defaultBlockState();
                case ARCANE_COURT -> Blocks.POLISHED_ANDESITE.defaultBlockState();
                case ARTISAN_MARKET -> Blocks.COBBLESTONE.defaultBlockState();
                case SHADOW_QUARTER -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                case RESIDENTIAL -> Blocks.DIRT_PATH.defaultBlockState();
            };
            BlockState curbBlock = (district == CityDistrict.SHADOW_QUARTER)
                    ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                    : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            BlockState yardBlock = (district == CityDistrict.GUILD_CENTER || district == CityDistrict.ARCANE_COURT)
                    ? Blocks.SMOOTH_STONE.defaultBlockState()
                    : Blocks.GRASS_BLOCK.defaultBlockState();

            boolean isGrandAxis = (this.gx == 0 || this.gz == 0);
            int roadMargin = isGrandAxis ? 3 : 2;

            int minX = Math.max(plot.minX(), chunkBox.minX());
            int maxX = Math.min(plot.maxX(), chunkBox.maxX());
            int minZ = Math.max(plot.minZ(), chunkBox.minZ());
            int maxZ = Math.min(plot.maxZ(), chunkBox.maxZ());

            // 1. Limpiar arriba y nivelar pavimento + cimientos
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    clearColumnAbove(level, chunkBox, x, this.baseY, this.baseY + 30, z);

                    boolean isOuterEdge = (x - plot.minX() < roadMargin) || (plot.maxX() - x < roadMargin)
                            || (z - plot.minZ() < roadMargin) || (plot.maxZ() - z < roadMargin);
                    boolean isCurb = !isOuterEdge && (
                            (x - plot.minX() == roadMargin) || (plot.maxX() - x == roadMargin)
                                    || (z - plot.minZ() == roadMargin) || (plot.maxZ() - z == roadMargin));

                    BlockState topSurface;
                    if (isOuterEdge) {
                        topSurface = roadBlock;
                    } else if (isCurb) {
                        topSurface = curbBlock;
                    } else {
                        topSurface = yardBlock;
                    }

                    fillColumnFoundation(level, chunkBox, x, this.baseY - 1, z, topSurface, Blocks.COBBLESTONE.defaultBlockState());
                }
            }

            // 2. Colocar edificio (.nbt de CTOV / Casa del Gremio)
            ResourceLocation loc = ResourceLocation.tryParse(this.templateId);
            StructureTemplateManager templateMgr = level.getLevel().getStructureManager();
            Optional<StructureTemplate> optTemplate = (loc != null) ? templateMgr.get(loc) : Optional.empty();

            int plotCenterX = (plot.minX() + plot.maxX()) / 2;
            int plotCenterZ = (plot.minZ() + plot.maxZ()) / 2;

            if (optTemplate.isPresent()) {
                StructureTemplate template = optTemplate.get();
                Rotation rot = Rotation.values()[Math.max(0, Math.min(3, this.rotationOrdinal))];
                StructurePlaceSettings settings = new StructurePlaceSettings()
                        .setRotation(rot)
                        .setBoundingBox(chunkBox)
                        .setIgnoreEntities(true)
                        .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                        .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                        .addProcessor(JigsawReplacementProcessor.INSTANCE);

                BoundingBox tBox = template.getBoundingBox(settings, BlockPos.ZERO);
                int offsetX = plotCenterX - (tBox.minX() + tBox.getXSpan() / 2);
                int offsetZ = plotCenterZ - (tBox.minZ() + tBox.getZSpan() / 2);
                int placeY = this.baseY - 1;
                if ("tenseicraft:guild_house".equals(this.templateId)) {
                    placeY = this.baseY; // guild_house no incluye capa de suelo inferior en todas sus zonas
                }
                BlockPos origin = new BlockPos(offsetX, placeY, offsetZ);
                template.placeInWorld(level, origin, origin, settings, random, 2);

                // Asegurar suelo sólido bajo todo el footprint de la plantilla tras colocarla
                BoundingBox placedBox = template.getBoundingBox(settings, origin);
                int fMinX = Math.max(placedBox.minX(), chunkBox.minX());
                int fMaxX = Math.min(placedBox.maxX(), chunkBox.maxX());
                int fMinZ = Math.max(placedBox.minZ(), chunkBox.minZ());
                int fMaxZ = Math.min(placedBox.maxZ(), chunkBox.maxZ());
                for (int x = fMinX; x <= fMaxX; x++) {
                    for (int z = fMinZ; z <= fMaxZ; z++) {
                        fillColumnFoundation(level, chunkBox, x, this.baseY - 2, z,
                                Blocks.STONE_BRICKS.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());
                    }
                }
            } else {
                // Fallback si el template no existiera
                placeFallbackHouse(level, chunkBox, plotCenterX, this.baseY, plotCenterZ);
            }

            // 3. Faroles en esquinas de intersección
            boolean soulLamp = (district == CityDistrict.SHADOW_QUARTER || district == CityDistrict.ARCANE_COURT);
            placeLampPost(level, chunkBox, plot.minX() + roadMargin, this.baseY, plot.minZ() + roadMargin, soulLamp);
            placeLampPost(level, chunkBox, plot.maxX() - roadMargin, this.baseY, plot.maxZ() - roadMargin, soulLamp);
        }

        private void placeFallbackHouse(WorldGenLevel level, BoundingBox chunkBox, int cx, int y, int cz) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    setIfInside(level, chunkBox, cx + dx, y - 1, cz + dz, Blocks.COBBLESTONE.defaultBlockState());
                    for (int dy = 0; dy <= 4; dy++) {
                        boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                        boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                        boolean door = (dz == 4 && Math.abs(dx) <= 0 && dy <= 1);
                        if (dy == 4) {
                            setIfInside(level, chunkBox, cx + dx, y + dy, cz + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        } else if (wall && !door) {
                            setIfInside(level, chunkBox, cx + dx, y + dy, cz + dz,
                                    corner ? Blocks.OAK_LOG.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // 2. MURALLA PERIMETRAL CON 4 PUERTAS CARDINALES Y TORRES DE ESQUINA
    // =========================================================================
    public static class CityWallPiece extends StructurePiece {

        private final int baseY;
        private final int centerX;
        private final int centerZ;
        private final int dir2D;

        public CityWallPiece(BoundingBox box, int baseY, int centerX, int centerZ, int dir2D) {
            super(ModStructures.CITY_WALL_PIECE.get(), 0, box);
            this.baseY = baseY;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.dir2D = dir2D;
        }

        public CityWallPiece(CompoundTag tag) {
            super(ModStructures.CITY_WALL_PIECE.get(), tag);
            this.baseY = tag.getInt("BaseY");
            this.centerX = tag.getInt("CenterX");
            this.centerZ = tag.getInt("CenterZ");
            this.dir2D = tag.getInt("Dir2D");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("BaseY", this.baseY);
            tag.putInt("CenterX", this.centerX);
            tag.putInt("CenterZ", this.centerZ);
            tag.putInt("Dir2D", this.dir2D);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            Direction side = Direction.from2DDataValue(this.dir2D);
            boolean alongX = (side == Direction.NORTH || side == Direction.SOUTH);

            int fixedCoord = alongX
                    ? (side == Direction.NORTH ? this.centerZ - CITY_HALF_EXTENT : this.centerZ + CITY_HALF_EXTENT - 1)
                    : (side == Direction.WEST ? this.centerX - CITY_HALF_EXTENT : this.centerX + CITY_HALF_EXTENT - 1);
            int spanCenter = alongX ? this.centerX : this.centerZ;

            for (int t = -CITY_HALF_EXTENT; t < CITY_HALF_EXTENT; t++) {
                int coord = spanCenter + t;
                int distFromGate = Math.abs(t);
                boolean inGateOpening = distFromGate <= 3;
                boolean isGatePillar = (distFromGate == 4 || distFromGate == 5);
                boolean isCornerTower = Math.abs(t) >= CITY_HALF_EXTENT - 4;
                int wallHeight = isCornerTower ? 11 : (isGatePillar ? 9 : 7);

                for (int w = -1; w <= 1; w++) {
                    int wx = alongX ? coord : fixedCoord + w;
                    int wz = alongX ? fixedCoord + w : coord;
                    if (!chunkBox.isInside(wx, this.baseY, wz)) continue;

                    clearColumnAbove(level, chunkBox, wx, this.baseY, this.baseY + 14, wz);
                    fillColumnFoundation(level, chunkBox, wx, this.baseY - 1, wz,
                            Blocks.STONE_BRICKS.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState());

                    if (inGateOpening) {
                        // Arco de entrada de 7x6 bloques libre arriba de calzada de piedra
                        setIfInside(level, chunkBox, wx, this.baseY - 1, wz, Blocks.STONE_BRICKS.defaultBlockState());
                        if (Math.abs(w) <= 1) {
                            setIfInside(level, chunkBox, wx, this.baseY + 6, wz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                            setIfInside(level, chunkBox, wx, this.baseY + 7, wz, Blocks.STONE_BRICKS.defaultBlockState());
                            if (distFromGate == 0) {
                                setIfInside(level, chunkBox, wx, this.baseY + 8, wz, Blocks.GOLD_BLOCK.defaultBlockState());
                            } else if ((distFromGate % 2) == 0) {
                                setIfInside(level, chunkBox, wx, this.baseY + 8, wz, Blocks.STONE_BRICK_WALL.defaultBlockState());
                            }
                        }
                        continue;
                    }

                    for (int dy = 0; dy <= wallHeight; dy++) {
                        boolean isBattlement = (dy == wallHeight);
                        boolean isOuterFace = Math.abs(w) == 1;
                        if (isBattlement) {
                            if (isOuterFace && ((coord & 1) == 0)) {
                                setIfInside(level, chunkBox, wx, this.baseY + dy, wz, Blocks.STONE_BRICK_SLAB.defaultBlockState());
                            }
                        } else if (dy == wallHeight - 1 && !isOuterFace) {
                            setIfInside(level, chunkBox, wx, this.baseY + dy, wz, Blocks.STONE_BRICKS.defaultBlockState());
                        } else if (isOuterFace || dy < wallHeight - 1) {
                            BlockState block = ((dy == 0 || isGatePillar) ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
                            setIfInside(level, chunkBox, wx, this.baseY + dy, wz, block);
                        }
                    }

                    if (isGatePillar && Math.abs(w) == 1 && distFromGate == 4) {
                        setIfInside(level, chunkBox, wx, this.baseY + 3, wz, Blocks.SHROOMLIGHT.defaultBlockState());
                        setIfInside(level, chunkBox, wx, this.baseY + wallHeight + 1, wz, Blocks.LANTERN.defaultBlockState());
                    }
                }
            }
        }
    }

    // =========================================================================
    // 3. CALZADA EXTERIOR SUR ("CAMINO REAL") — PUNTO DE INICIO DEL JUGADOR
    // =========================================================================
    public static class CityApproachPiece extends StructurePiece {

        private final int baseY;
        private final int centerX;
        private final int centerZ;

        public CityApproachPiece(BoundingBox box, int baseY, int centerX, int centerZ) {
            super(ModStructures.CITY_APPROACH_PIECE.get(), 0, box);
            this.baseY = baseY;
            this.centerX = centerX;
            this.centerZ = centerZ;
        }

        public CityApproachPiece(CompoundTag tag) {
            super(ModStructures.CITY_APPROACH_PIECE.get(), tag);
            this.baseY = tag.getInt("BaseY");
            this.centerX = tag.getInt("CenterX");
            this.centerZ = tag.getInt("CenterZ");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("BaseY", this.baseY);
            tag.putInt("CenterX", this.centerX);
            tag.putInt("CenterZ", this.centerZ);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            int startZ = this.centerZ + CITY_HALF_EXTENT;
            int endZ = this.centerZ + CITY_HALF_EXTENT + 24;
            int spawnZ = this.centerZ + SOUTH_SPAWN_OFFSET_Z;

            for (int z = startZ; z <= endZ; z++) {
                boolean nearSpawnCircle = Math.abs(z - spawnZ) <= 4;
                int halfW = nearSpawnCircle ? 5 : 4;
                for (int dx = -halfW; dx <= halfW; dx++) {
                    int x = this.centerX + dx;
                    if (x < chunkBox.minX() || x > chunkBox.maxX() || z < chunkBox.minZ() || z > chunkBox.maxZ()) {
                        continue;
                    }
                    clearColumnAbove(level, chunkBox, x, this.baseY, this.baseY + 10, z);
                    boolean isCurb = Math.abs(dx) == halfW;
                    boolean isCenterSeal = nearSpawnCircle && Math.abs(dx) <= 1 && Math.abs(z - spawnZ) <= 1;
                    BlockState top = isCenterSeal ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : (isCurb ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState());
                    fillColumnFoundation(level, chunkBox, x, this.baseY - 1, z, top, Blocks.COBBLESTONE.defaultBlockState());
                }

                if ((z - startZ) % 6 == 0) {
                    placeLampPost(level, chunkBox, this.centerX - halfW, this.baseY, z, false);
                    placeLampPost(level, chunkBox, this.centerX + halfW, this.baseY, z, false);
                }
            }
        }
    }
}
