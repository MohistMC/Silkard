package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(DropItemDispenseBehavior.class)
public class MixinDropItemDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent in spawnItem
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        ItemStack itemStack = dispensed.split(1);
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        Position position = DispenserBlock.getDispensePosition(source);

        DispenseBehavior.DispenseResult result = DispenseEventHooks.spawnItem(source.level(), itemStack, 6, direction, position, source);
        if (result != null) {
            if (!(result instanceof DispenseBehavior.DispenseResult.Success)) {
                dispensed.grow(1);
            }
            return result;
        }

        return DispenseBehavior.DispenseResult.success(dispensed);
    }
}
