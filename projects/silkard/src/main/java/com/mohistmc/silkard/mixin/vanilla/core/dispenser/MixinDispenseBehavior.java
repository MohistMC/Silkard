package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import com.mohistmc.silkard.injected.world.level.block.ContextDispenserBlock;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(DispenseBehavior.class)
public interface MixinDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - support chaining to the behavior of a replaced item
     */
    @Overwrite
    static ItemStack dispense(Iterable<DispenseBehavior> behaviors, BlockSource source, ItemStack dispensed) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);

        for (DispenseBehavior behavior : behaviors) {
            DispenseBehavior.DispenseResult result = behavior.execute(source, dispensed);
            ItemStack next = DispenseEventHooks.takeChain();
            if (next != null) {
                DispenserBlock block = (DispenserBlock) source.state().getBlock();
                List<DispenseBehavior> list = ((ContextDispenserBlock) block).silkard$getDispenseMethods(source.level(), next);
                return dispense(list, source, next);
            }

            if (result.shouldStop()) {
                behavior.playAnimation(source, direction);
                if (result instanceof DispenseBehavior.DispenseResult.Success) {
                    behavior.playSuccessSound(source);
                    return ((DispenseBehavior.DispenseResult.Success) result).remaining();
                }

                behavior.playFailureSound(source);
                return dispensed;
            }
        }

        source.level().levelEvent(1001, source.pos(), 0);
        source.level().levelEvent(2000, source.pos(), direction.get3DDataValue());
        return dispensed;
    }
}
