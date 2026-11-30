package com.mohistmc.silkard.mixin.vanilla.world.level.levelgen.structure.placement;

import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSpreadingStructurePlacement.class)
public interface MixinAbstractSpreadingStructurePlacement {

    @Invoker("frequencyReductionMethod")
    AbstractSpreadingStructurePlacement.FrequencyReductionMethod silkard$frequencyReductionMethod();

    @Invoker("frequency")
    float silkard$frequency();

    @Invoker("salt")
    int silkard$salt();

    @Invoker("exclusionZone")
    Optional<AbstractSpreadingStructurePlacement.ExclusionZone> silkard$exclusionZone();
}
