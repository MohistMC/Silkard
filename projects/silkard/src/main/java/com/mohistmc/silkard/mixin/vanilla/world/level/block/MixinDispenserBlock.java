package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.mohistmc.silkard.injected.world.level.block.ContextDispenserBlock;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(DispenserBlock.class)
public abstract class MixinDispenserBlock implements ContextDispenserBlock {

    @Shadow
    protected abstract List<DispenseBehavior> getDispenseMethods(ServerLevel level, ItemStack itemStack);

    @Override
    public List<DispenseBehavior> silkard$getDispenseMethods(ServerLevel level, ItemStack itemStack) {
        return this.getDispenseMethods(level, itemStack);
    }
}
