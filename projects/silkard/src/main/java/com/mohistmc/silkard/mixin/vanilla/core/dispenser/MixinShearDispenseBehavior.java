package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.ShearDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ShearDispenseBehavior.class)
public class MixinShearDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent + BlockShearEntityEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        ServerLevel level = source.level();

        // CraftBukkit start
        org.bukkit.block.Block bukkitBlock = org.bukkit.craftbukkit.block.CraftBlock.at(level, source.pos());
        CraftItemStack craftItem = CraftItemStack.asCraftMirror(dispensed);

        BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(level, source, dispensed, new org.bukkit.util.Vector(0, 0, 0));
        if (event.isCancelled()) {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }

        if (!event.getItem().equals(craftItem)) {
            DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
        // CraftBukkit end

        BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        if (!silkard$tryShearBeehive(level, dispensed, pos) && !silkard$tryShearEntity(level, pos, dispensed, bukkitBlock, craftItem)) { // CraftBukkit
            return DispenseBehavior.DispenseResult.failure();
        }

        dispensed.hurtAndBreak(1, level, null, itemStack -> {
        });
        return DispenseBehavior.DispenseResult.success(dispensed);
    }

    @Unique
    private static boolean silkard$tryShearBeehive(ServerLevel level, ItemStack tool, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.BEEHIVES, s -> s.getBlock() instanceof BeehiveBlock)) {
            int honeyLevel = state.getValueOrElse(BeehiveBlock.HONEY_LEVEL, 0);
            if (honeyLevel >= 5) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS);
                BeehiveBlock.dropHoneycomb(level, tool, state, level.getBlockEntity(pos), null, pos);
                ((BeehiveBlock) state.getBlock()).releaseBeesAndResetHoneyLevel(level, state, pos, null, BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED);
                level.gameEvent(null, GameEvent.SHEAR, pos);
                return true;
            }
        }

        return false;
    }

    // CraftBukkit - add event args, fire BlockShearEntityEvent
    @Unique
    private static boolean silkard$tryShearEntity(ServerLevel level, BlockPos pos, ItemStack tool, org.bukkit.block.Block bukkitBlock, CraftItemStack craftItem) {
        for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(pos), EntitySelector.NO_SPECTATORS)) {
            if (entity.shearOffAllLeashConnections(null)) {
                return true;
            }

            if (entity.isAlive() && entity instanceof Shearable shearable) {
                if (shearable.readyForShearing()) {
                    // CraftBukkit start
                    if (CraftEventFactory.callBlockShearEntityEvent(entity, bukkitBlock, craftItem).isCancelled()) {
                        continue;
                    }
                    // CraftBukkit end
                    shearable.shear(level, SoundSource.BLOCKS, tool);
                    level.gameEvent(null, GameEvent.SHEAR, pos);
                    return true;
                }
            }
        }

        return false;
    }
}
