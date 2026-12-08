package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.InsertIntoContainerDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.bukkit.craftbukkit.inventory.CraftInventoryDoubleChest;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(InsertIntoContainerDispenseBehavior.class)
public class MixinInsertIntoContainerDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - InventoryMoveItemEvent when pushing items into other inventories
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        ServerLevel level = source.level();
        BlockPos pos = source.pos();
        Direction direction = level.getBlockState(pos).getValue(DropperBlock.FACING);
        Container into = HopperBlockEntity.getContainerAt(level, pos.relative(direction));
        if (into == null) {
            return DispenseBehavior.DispenseResult.failure();
        }

        // CraftBukkit start
        CraftItemStack oitemstack = CraftItemStack.asCraftMirror(dispensed.copyWithCount(1));

        org.bukkit.inventory.Inventory destinationInventory;
        // Have to special case large chests as they work oddly
        if (into instanceof CompoundContainer compoundContainer) {
            destinationInventory = new CraftInventoryDoubleChest(compoundContainer);
        } else {
            destinationInventory = into.getOwner().getInventory();
        }

        InventoryMoveItemEvent event = new InventoryMoveItemEvent(source.blockEntity().getOwner().getInventory(), oitemstack, destinationInventory, true);
        level.getCraftServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        ItemStack remaining = HopperBlockEntity.addItem(source.blockEntity(), into, CraftItemStack.asNMSCopy(event.getItem()), direction.getOpposite());
        if (event.getItem().equals(oitemstack) && remaining.isEmpty()) {
            // CraftBukkit end
            remaining = dispensed.copy();
            remaining.shrink(1);
            return DispenseBehavior.DispenseResult.success(remaining);
        } else {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
    }
}
