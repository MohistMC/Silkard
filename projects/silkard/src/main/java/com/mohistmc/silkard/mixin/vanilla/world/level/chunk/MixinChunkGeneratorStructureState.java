package com.mohistmc.silkard.mixin.vanilla.world.level.chunk;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkGeneratorStructureState.class)
public interface MixinChunkGeneratorStructureState {

    @Mutable
    @Accessor("possibleStructureSets")
    void silkard$setPossibleStructureSets(List<Holder<StructureSet>> structureSets);
}
