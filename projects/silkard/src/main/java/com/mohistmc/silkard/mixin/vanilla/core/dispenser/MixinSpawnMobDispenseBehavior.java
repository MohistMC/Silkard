package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.SpawnMobDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SpawnMobDispenseBehavior.class)
public class MixinSpawnMobDispenseBehavior {

    @Shadow
    @Final
    private static Logger LOGGER;

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        EntityType<?> type = TypedEntityData.getType(dispensed);
        if (type == null) {
            return DispenseBehavior.DispenseResult.failure();
        }

        // CraftBukkit start
        ServerLevel level = source.level();
        ItemStack itemstack1 = dispensed.split(1);
        CraftItemStack craftItem = CraftItemStack.asCraftMirror(itemstack1);

        BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(level, source, itemstack1, new org.bukkit.util.Vector(0, 0, 0));
        if (event.isCancelled()) {
            dispensed.grow(1);
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        if (!event.getItem().equals(craftItem)) {
            dispensed.grow(1);
            DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
        // CraftBukkit end

        try {
            Entity spawned = type.spawn(source.level(), dispensed, null, source.pos().relative(direction), EntitySpawnReason.DISPENSER, direction != Direction.UP, false);
            if (spawned == null) {
                return DispenseBehavior.DispenseResult.failure();
            }
        } catch (Exception e) {
            LOGGER.error("Error while dispensing spawn egg from dispenser at {}", source.pos(), e);
            return DispenseBehavior.DispenseResult.failure();
        }

        // dispensed.shrink(1); // CraftBukkit - handled during event processing
        source.level().gameEvent(null, GameEvent.ENTITY_PLACE, source.pos());
        return DispenseBehavior.DispenseResult.success(dispensed);
    }
}
