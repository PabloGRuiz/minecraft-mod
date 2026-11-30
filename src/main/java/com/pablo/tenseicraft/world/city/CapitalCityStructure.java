package com.pablo.tenseicraft.world.city;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.Optional;

/**
 * Súper Ciudad amurallada de 9x9 manzanas (180x180 bloques) dividida en 5 distritos temáticos.
 * Combina edificios de CTOV (.nbt) y la Casa del Gremio (tenseicraft:guild_house).
 */
public class CapitalCityStructure extends Structure {

    public static final MapCodec<CapitalCityStructure> CODEC = simpleCodec(CapitalCityStructure::new);

    public CapitalCityStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        boolean isInitialCapital = (chunkPos.x == 0 && chunkPos.z == 0);

        int centerX = chunkPos.getMiddleBlockX();
        int centerZ = chunkPos.getMiddleBlockZ();
        int seaLevel = context.chunkGenerator().getSeaLevel();

        int centerSurface = context.chunkGenerator().getBaseHeight(
                centerX, centerZ, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());

        if (!isInitialCapital) {
            Holder<Biome> biome = context.chunkGenerator().getBiomeSource().getNoiseBiome(
                    QuartPos.fromBlock(centerX),
                    QuartPos.fromBlock(centerSurface),
                    QuartPos.fromBlock(centerZ),
                    context.randomState().sampler()
            );
            if (!context.validBiome().test(biome)
                    || biome.is(BiomeTags.IS_OCEAN)
                    || biome.is(BiomeTags.IS_DEEP_OCEAN)
                    || biome.is(BiomeTags.IS_RIVER)) {
                return Optional.empty();
            }
            if (centerSurface < seaLevel - 2 || centerSurface > 106) {
                return Optional.empty();
            }
        }

        // Muestreo de alturas alrededor del centro para suavizar la plataforma de la ciudad
        int sampleSum = centerSurface;
        int sampleCount = 1;
        int[][] offsets = {{-40, 0}, {40, 0}, {0, -40}, {0, 40}};
        for (int[] off : offsets) {
            int h = context.chunkGenerator().getBaseHeight(
                    centerX + off[0], centerZ + off[1],
                    Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            if (h >= seaLevel - 4 && h <= 118) {
                sampleSum += h;
                sampleCount++;
            }
        }
        int baseY = Math.max(seaLevel + 2, Math.min(108, Math.round((float) sampleSum / sampleCount)));
        BlockPos origin = new BlockPos(centerX, baseY, centerZ);

        return Optional.of(new GenerationStub(origin, builder -> generatePieces(builder, context, centerX, baseY, centerZ, isInitialCapital)));
    }

    private void generatePieces(StructurePiecesBuilder builder, GenerationContext context,
                                int centerX, int baseY, int centerZ, boolean isInitialCapital) {
        WorldgenRandom rand = new WorldgenRandom(new LegacyRandomSource(context.seed() ^ (centerX * 341873128712L + centerZ * 132897987541L)));
        CapitalCityPieces.assembleCity(builder, rand, centerX, baseY, centerZ, isInitialCapital);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CAPITAL_CITY.get();
    }
}
