package com.mohistmc.silkard.bukkit;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.util.CraftVector;
import org.bukkit.event.block.BlockDispenseEvent;

/**
 * Shared CraftBukkit dispense event helpers for 26.4 dispense behaviors.
 */
public final class DispenseEventHooks {

    // CraftBukkit - chained behavior target for the current dispense call
    private static final ThreadLocal<ItemStack> CHAIN = new ThreadLocal<>();

    private DispenseEventHooks() {
    }

    public static BlockDispenseEvent callBlockDispenseEvent(Level level, BlockSource source, ItemStack mirrored, org.bukkit.util.Vector velocity) {
        org.bukkit.block.Block block = CraftBlock.at(level, source.pos());
        CraftItemStack craftItem = CraftItemStack.asCraftMirror(mirrored);
        BlockDispenseEvent event = new BlockDispenseEvent(block, craftItem.clone(), velocity);
        level.getCraftServer().getPluginManager().callEvent(event);
        return event;
    }

    public static void chain(ItemStack next) {
        CHAIN.set(next);
    }

    public static ItemStack takeChain() {
        ItemStack next = CHAIN.get();
        CHAIN.remove();
        return next;
    }

    /**
     * CraftBukkit - event aware version of {@code DropItemDispenseBehavior#spawnItem}.
     *
     * @return null when the item was dropped, otherwise the result the caller must return
     */
    public static DispenseBehavior.DispenseResult spawnItem(Level level, ItemStack itemStack, int accuracy, Direction direction, Position position, BlockSource source) {
        if (itemStack.isEmpty()) {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
        ItemEntity itemEntity = prepareItem(level, itemStack, accuracy, direction, position);

        BlockDispenseEvent event = callBlockDispenseEvent(level, source, itemStack, CraftVector.toBukkit(itemEntity.getDeltaMovement()));
        if (event.isCancelled()) {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        itemEntity.setItem(CraftItemStack.asNMSCopy(event.getItem()));
        itemEntity.setDeltaMovement(CraftVector.toNMS(event.getVelocity()));

        if (!event.getItem().getType().equals(CraftItemStack.asCraftMirror(itemStack).getType())) {
            chain(CraftItemStack.asNMSCopy(event.getItem()));
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        level.addFreshEntity(itemEntity);
        return null;
    }

    private static ItemEntity prepareItem(Level level, ItemStack itemStack, int accuracy, Direction direction, Position position) {
        double spawnX = position.x();
        double spawnY = position.y();
        double spawnZ = position.z();
        if (direction.getAxis() == Direction.Axis.Y) {
            spawnY -= 0.125;
        } else {
            spawnY -= 0.15625;
        }

        ItemEntity itemEntity = new ItemEntity(level, spawnX, spawnY, spawnZ, itemStack);
        RandomSource random = level.getRandom();
        double pow = random.nextDouble() * 0.1 + 0.2;
        itemEntity.setDeltaMovement(
                random.triangle(direction.getStepX() * pow, 0.0172275 * accuracy),
                random.triangle(0.2, 0.0172275 * accuracy),
                random.triangle(direction.getStepZ() * pow, 0.0172275 * accuracy)
        );
        return itemEntity;
    }
}
