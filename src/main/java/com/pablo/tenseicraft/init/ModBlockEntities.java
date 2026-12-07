package com.pablo.tenseicraft.init;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.blocks.WantedPosterBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TenseiCraftMod.MOD_ID);

    public static final Supplier<BlockEntityType<WantedPosterBlockEntity>> WANTED_POSTER =
            BLOCK_ENTITIES.register("wanted_poster",
                    () -> BlockEntityType.Builder.of(
                            WantedPosterBlockEntity::new,
                            ModBlocks.WANTED_POSTER.get()
                    ).build(null));
}
