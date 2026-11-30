package com.pablo.tenseicraft.init;

import com.mojang.serialization.MapCodec;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.items.SpiritualSwordItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registro de partículas personalizadas recoloreables de TenseiCraft.
 */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, TenseiCraftMod.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> ELEMENTAL_ORB =
            PARTICLE_TYPES.register("elemental_orb", () -> new ParticleType<ColorParticleOption>(false) {
                @Override
                public MapCodec<ColorParticleOption> codec() {
                    return ColorParticleOption.codec(this);
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                    StreamCodec<? super ByteBuf, ColorParticleOption> base = ColorParticleOption.streamCodec(this);
                    return base;
                }
            });

    public static ColorParticleOption elementalOrb(int argb) {
        return ColorParticleOption.create(ELEMENTAL_ORB.get(), argb);
    }

    public static ColorParticleOption elementalOrb(SpiritualSwordItem.BladeElement element) {
        int color = switch (element != null ? element : SpiritualSwordItem.BladeElement.NONE) {
            case IGNIS -> 0xFFFF6B1A;   // Naranja solar vivo
            case FULGUR -> 0xFFFFE63B;  // Amarillo relámpago
            case GLACIES -> 0xFF6BE8FF; // Cian escarcha
            case UMBRA -> 0xFF9B30FF;   // Púrpura abisal
            case LUX -> 0xFFFFF5B8;     // Dorado luminoso
            case NATURA -> 0xFF3CE068;  // Verde esmeralda
            case SANGUIS -> 0xFFE0162B; // Carmesí sangre
            case ARCANA -> 0xFFE65CFF;  // Magenta arcano
            case NONE -> 0xFF88F2FF;    // Aqua espiritual puro
        };
        return elementalOrb(color);
    }

    private ModParticles() {}
}
