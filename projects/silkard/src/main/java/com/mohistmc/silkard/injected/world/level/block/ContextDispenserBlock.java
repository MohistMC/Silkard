package com.mohistmc.silkard.injected.world.level.block;

import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public interface ContextDispenserBlock {

    default List<DispenseBehavior> silkard$getDispenseMethods(ServerLevel level, ItemStack itemStack) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
