package com.pablo.tenseicraft.mixin;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Expone el nivel asociado al StructureManager para identificar la dimensión durante worldgen.
 */
@Mixin(StructureManager.class)
public interface StructureManagerAccessor {

    @Accessor("level")
    LevelAccessor tenseicraft$getLevel();
}
