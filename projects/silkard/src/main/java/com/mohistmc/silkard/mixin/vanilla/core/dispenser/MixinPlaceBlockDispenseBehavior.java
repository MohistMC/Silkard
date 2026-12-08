package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.PlaceBlockDispenseBehavior;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.DispenserBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PlaceBlockDispenseBehavior.class)
public class MixinPlaceBlockDispenseBehavior {

    @Shadow
    @Final
    private static Logger LOGGER;

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        if (dispensed.getItem() instanceof BlockItem blockItem) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            BlockPos relativePos = source.pos().relative(facing);
            Direction clickedFace = source.level().isEmptyBlock(relativePos.below()) ? facing : Direction.UP;

            // CraftBukkit start
            org.bukkit.block.Block bukkitBlock = org.bukkit.craftbukkit.block.CraftBlock.at(source.level(), source.pos());
            CraftItemStack craftItem = CraftItemStack.asCraftMirror(dispensed);

            BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(source.level(), source, dispensed, new org.bukkit.util.Vector(relativePos.getX(), relativePos.getY(), relativePos.getZ()));
            if (event.isCancelled()) {
                return DispenseBehavior.DispenseResult.stoppingFailure();
            }

            if (!event.getItem().equals(craftItem)) {
                DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
                return DispenseBehavior.DispenseResult.stoppingFailure();
            }
            // CraftBukkit end

            try {
                boolean placed = blockItem.place(new DirectionalPlaceContext(source.level(), relativePos, facing, dispensed, clickedFace)).consumesAction();
                if (placed) {
                    return DispenseBehavior.DispenseResult.success(dispensed);
                }
            } catch (Exception e) {
                LOGGER.error("Error trying to place block at {}", relativePos, e);
            }
        }

        return DispenseBehavior.DispenseResult.failure();
    }
}
