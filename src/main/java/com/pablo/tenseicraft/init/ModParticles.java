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

    public static int getElementColorRgb(SpiritualSwordItem.BladeElement element) {
        return switch (element != null ? element : SpiritualSwordItem.BladeElement.NONE) {
            case IGNIS -> 0xFF6B1A;   // Naranja solar vivo
            case FULGUR -> 0xFFE63B;  // Amarillo relámpago
            case GLACIES -> 0x6BE8FF; // Cian escarcha
            case UMBRA -> 0x9B30FF;   // Púrpura abisal
            case LUX -> 0xFFF5B8;     // Dorado luminoso
            case NATURA -> 0x3CE068;  // Verde esmeralda
            case SANGUIS -> 0xE0162B; // Carmesí sangre
            case ARCANA -> 0xE65CFF;  // Magenta arcano
            case NONE -> 0x88F2FF;    // Aqua espiritual puro
        };
    }

    public static ColorParticleOption elementalOrb(SpiritualSwordItem.BladeElement element) {
        return elementalOrb(0xFF000000 | getElementColorRgb(element));
    }

    private ModParticles() {}
}
