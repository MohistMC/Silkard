package com.mohistmc.silkard.mixin.vanilla.server.level;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import org.spigotmc.TrackingRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChunkMap.class)
public abstract class MixinChunkMapTrackingRange {

    @ModifyVariable(method = "addEntity", index = 3, at = @At(value = "LOAD", ordinal = 0))
    private int silkard$trackingRange(int defaultRange, Entity entity) {
        return TrackingRange.getEntityTrackingRange(entity, defaultRange);
    }
}
