package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.PlaceMinecartDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlaceMinecartDispenseBehavior.class)
public class MixinPlaceMinecartDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        ServerLevel level = source.level();
        Vec3 center = source.center();
        double spawnX = center.x() + direction.getStepX() * 1.125;
        double spawnY = Math.floor(center.y()) + direction.getStepY();
        double spawnZ = center.z() + direction.getStepZ() * 1.125;
        BlockPos front = source.pos().relative(direction);
        BlockState blockFront = level.getBlockState(front);
        double yOffset;
        if (blockFront.is(BlockTags.RAILS)) {
            if (silkard$getRailShape(blockFront).isSlope()) {
                yOffset = 0.6;
            } else {
                yOffset = 0.1;
            }
        } else {
            if (!blockFront.isAir()) {
                return DispenseBehavior.DispenseResult.failure();
            }

            BlockState blockBelow = level.getBlockState(front.below());
            if (!blockBelow.is(BlockTags.RAILS)) {
                return DispenseBehavior.DispenseResult.failure();
            }

            if (direction != Direction.DOWN && silkard$getRailShape(blockBelow).isSlope()) {
                yOffset = -0.4;
            } else {
                yOffset = -0.9;
            }
        }

        Vec3 spawnPos = new Vec3(spawnX, spawnY + yOffset, spawnZ);

        // CraftBukkit start
        ItemStack itemstack1 = dispensed.split(1);
        CraftItemStack craftItem = CraftItemStack.asCraftMirror(itemstack1);

        BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(level, source, itemstack1, new org.bukkit.util.Vector(spawnPos.x, spawnPos.y, spawnPos.z));
        if (event.isCancelled()) {
            dispensed.grow(1);
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        if (!event.getItem().equals(craftItem)) {
            dispensed.grow(1);
            DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        AbstractMinecart minecart = AbstractMinecart.createMinecart(level, event.getVelocity().getX(), event.getVelocity().getY(), event.getVelocity().getZ(), EntitySpawnReason.DISPENSER, itemstack1, null);
        // CraftBukkit end

        if (minecart != null) {
            if (!level.addFreshEntity(minecart)) {
                dispensed.grow(1);
            }
            // dispensed.shrink(1); // CraftBukkit - handled during event processing
            return DispenseBehavior.DispenseResult.success(dispensed);
        } else {
            return DispenseBehavior.DispenseResult.failure();
        }
    }

    @Unique
    private static RailShape silkard$getRailShape(BlockState blockFront) {
        return blockFront.getBlock() instanceof BaseRailBlock railBlock ? blockFront.getValue(railBlock.getShapeProperty()) : RailShape.NORTH_SOUTH;
    }
}
