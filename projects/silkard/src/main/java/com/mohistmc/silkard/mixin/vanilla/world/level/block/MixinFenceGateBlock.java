package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FenceGateBlock.class)
public class MixinFenceGateBlock {

    // CraftBukkit - BlockRedstoneEvent
    @ModifyExpressionValue(method = "neighborChanged", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasNeighborSignal(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean silkard$blockRedstoneEvent(boolean hasPower, BlockState state, Level level, BlockPos pos, Block block,
                                               @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()) {
            boolean oldPowered = state.getValue(FenceGateBlock.POWERED);
            if (oldPowered != hasPower) {
                int newPower = hasPower ? 15 : 0;
                int oldPower = oldPowered ? 15 : 0;
                org.bukkit.block.Block bukkitBlock = CraftBlock.at(level, pos);
                BlockRedstoneEvent event = new BlockRedstoneEvent(bukkitBlock, oldPower, newPower);
                level.getCraftServer().getPluginManager().callEvent(event);
                hasPower = event.getNewCurrent() > 0;
            }
        }
        return hasPower;
    }
}
