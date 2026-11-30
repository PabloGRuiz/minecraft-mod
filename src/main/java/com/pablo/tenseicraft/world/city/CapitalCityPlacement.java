package com.pablo.tenseicraft.world.city;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * Coloca SIEMPRE la Ciudad Capital Inicial en el chunk (0, 0) del Overworld
 * y permite generar con rara probabilidad otras Súper Ciudades alejadas en el mundo.
 */
public class CapitalCityPlacement extends StructurePlacement {

    public static final MapCodec<CapitalCityPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            placementCodec(instance).and(instance.group(
                    ExtraCodecs.POSITIVE_INT.fieldOf("spacing").forGetter(p -> p.spacing),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("separation").forGetter(p -> p.separation)
            )).apply(instance, CapitalCityPlacement::new)
    );

    public static final int DEFAULT_SPACING = 96;
    public static final int DEFAULT_SEPARATION = 64;
    public static final int DEFAULT_SALT = 71930421;
    public static final int PROTECTION_RADIUS_CHUNKS = 10;

    private final int spacing;
    private final int separation;

    public CapitalCityPlacement(
            Vec3i locateOffset,
            FrequencyReductionMethod frequencyReductionMethod,
            float frequency,
            int salt,
            Optional<ExclusionZone> exclusionZone,
            int spacing,
            int separation
    ) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone);
        this.spacing = Math.max(16, spacing);
        this.separation = Math.min(this.spacing - 1, Math.max(0, separation));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        // Garantizado: Ciudad Capital Inicial centrada en el chunk (0, 0)
        if (chunkX == 0 && chunkZ == 0) {
            return true;
        }
        return isOuterCityChunk(state.getLevelSeed(), chunkX, chunkZ, this.spacing, this.separation, this.salt());
    }

    public static boolean isOuterCityChunk(long seed, int chunkX, int chunkZ, int spacing, int separation, int salt) {
        // Mantener un cinturón despejado cerca del origen (~500 bloques) antes de generar otras súper ciudades raras
        if (Math.abs(chunkX) < 32 && Math.abs(chunkZ) < 32) {
            return false;
        }

        int regX = Math.floorDiv(chunkX, spacing);
        int regZ = Math.floorDiv(chunkZ, spacing);

        WorldgenRandom rand = new WorldgenRandom(new LegacyRandomSource(0L));
        rand.setLargeFeatureWithSalt(seed, regX, regZ, salt);

        int spreadRange = Math.max(1, spacing - separation);
        int targetX = regX * spacing + rand.nextInt(spreadRange);
        int targetZ = regZ * spacing + rand.nextInt(spreadRange);

        if (chunkX != targetX || chunkZ != targetZ) {
            return false;
        }

        // Probabilidad rara (~35% por celda enorme de 96x96 chunks)
        return rand.nextFloat() < 0.35F;
    }

    /**
     * Determina si un chunk pertenece a la zona protegida de la Ciudad Capital Inicial o de cualquier Súper Ciudad rara,
     * para impedir que otras estructuras (por ejemplo ISB, aldeas o mazmorras) se generen encima y la destruyan.
     */
    public static boolean isProtectedCityChunk(long seed, int chunkX, int chunkZ) {
        if (chunkX >= -PROTECTION_RADIUS_CHUNKS && chunkX <= PROTECTION_RADIUS_CHUNKS
                && chunkZ >= -PROTECTION_RADIUS_CHUNKS && chunkZ <= PROTECTION_RADIUS_CHUNKS + 1) {
            return true;
        }

        if (Math.abs(chunkX) < 32 - PROTECTION_RADIUS_CHUNKS && Math.abs(chunkZ) < 32 - PROTECTION_RADIUS_CHUNKS) {
            return false;
        }

        int baseRegX = Math.floorDiv(chunkX, DEFAULT_SPACING);
        int baseRegZ = Math.floorDiv(chunkZ, DEFAULT_SPACING);
        int spreadRange = Math.max(1, DEFAULT_SPACING - DEFAULT_SEPARATION);
        WorldgenRandom rand = new WorldgenRandom(new LegacyRandomSource(0L));

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int regX = baseRegX + dx;
                int regZ = baseRegZ + dz;
                rand.setLargeFeatureWithSalt(seed, regX, regZ, DEFAULT_SALT);
                int targetX = regX * DEFAULT_SPACING + rand.nextInt(spreadRange);
                int targetZ = regZ * DEFAULT_SPACING + rand.nextInt(spreadRange);
                if (Math.abs(targetX) < 32 && Math.abs(targetZ) < 32) {
                    continue;
                }
                if (rand.nextFloat() < 0.35F
                        && Math.abs(chunkX - targetX) <= PROTECTION_RADIUS_CHUNKS
                        && Math.abs(chunkZ - targetZ) <= PROTECTION_RADIUS_CHUNKS) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModStructures.CAPITAL_CITY_PLACEMENT.get();
    }
}
