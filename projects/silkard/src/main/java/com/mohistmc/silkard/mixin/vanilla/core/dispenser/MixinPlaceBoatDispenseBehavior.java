package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.PlaceBoatDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(PlaceBoatDispenseBehavior.class)
public class MixinPlaceBoatDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        EntityType<?> type = TypedEntityData.getType(dispensed);
        if (type == null) {
            return DispenseBehavior.DispenseResult.failure();
        }

        Direction direction = source.state().getValue(DispenserBlock.FACING);
        ServerLevel level = source.level();
        Vec3 center = source.center();
        double justOutsideDispenser = 0.5625 + type.getWidth() / 2.0;
        double spawnX = center.x() + direction.getStepX() * justOutsideDispenser;
        double spawnY = center.y() + direction.getStepY() * 1.125F;
        double spawnZ = center.z() + direction.getStepZ() * justOutsideDispenser;
        BlockPos frontPos = source.pos().relative(direction);
        double yOffset;
        if (level.getFluidState(frontPos).is(FluidTags.WATER)) {
            yOffset = 1.0;
        } else {
            if (!level.getBlockState(frontPos).isAir() || !level.getFluidState(frontPos.below()).is(FluidTags.WATER)) {
                return DispenseBehavior.DispenseResult.failure();
            }

            yOffset = 0.0;
        }

        // CraftBukkit start
        ItemStack itemstack1 = dispensed.split(1);
        BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(level, source, itemstack1, new org.bukkit.util.Vector(spawnX, spawnY + yOffset, spawnZ));
        if (event.isCancelled()) {
            dispensed.grow(1);
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        if (!event.getItem().equals(CraftItemStack.asCraftMirror(itemstack1))) {
            dispensed.grow(1);
            DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
        // CraftBukkit end

        if (type.create(level, EntitySpawnReason.DISPENSER) instanceof AbstractBoat boat) {
            boat.setInitialPos(event.getVelocity().getX(), event.getVelocity().getY(), event.getVelocity().getZ()); // CraftBukkit
            EntityType.<AbstractBoat>createDefaultStackConfig(level, dispensed, null).apply(boat);
            boat.setYRot(direction.toYRot());
            if (!level.addFreshEntity(boat)) dispensed.grow(1); // CraftBukkit
            // dispensed.shrink(1); // CraftBukkit - handled during event processing
            return DispenseBehavior.DispenseResult.success(dispensed);
        } else {
            return DispenseBehavior.DispenseResult.failure();
        }
    }
}
