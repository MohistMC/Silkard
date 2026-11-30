package com.mohistmc.silkard.mixin.vanilla.world.level.block.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mohistmc.silkard.injected.world.ContextContainer;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.craftbukkit.inventory.CraftInventoryDoubleChest;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.inventory.HopperInventorySearchEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Mgazul
 * @date 2026/11/1
 */
@Mixin(value = HopperBlockEntity.class, priority = 199)
public abstract class MixinHopperBlockEntity extends RandomizableContainerBlockEntity {

    // @formatter:off
    @Shadow private NonNullList<ItemStack> items;
    @Shadow private static Container getAttachedContainer(Level level, BlockPos pos, HopperBlockEntity self) { throw new AssertionError(); }
    @Shadow private static boolean isFullContainer(Container container, Direction direction) { throw new AssertionError(); }
    @Shadow private static boolean canTakeItemFromContainer(Container into, Container from, ItemStack stack, int slot, Direction direction) { throw new AssertionError(); }
    @Shadow private void setCooldown(int time) { throw new AssertionError(); }
    @Unique public List<HumanEntity> transaction = new ArrayList<>();
    @Unique private int maxStack = ContextContainer.MAX_STACK;
    // @formatter:on

    protected MixinHopperBlockEntity() {
        super(null, null, null);
    }

    // CraftBukkit start - container accessors
    public List<ItemStack> getContents() {
        return this.items;
    }

    public void onOpen(CraftHumanEntity who) {
        this.transaction.add(who);
    }

    public void onClose(CraftHumanEntity who) {
        this.transaction.remove(who);
    }

    public List<HumanEntity> getViewers() {
        return this.transaction;
    }

    @Override
    public int getMaxStackSize() {
        return this.maxStack;
    }

    public void setMaxStackSize(int size) {
        this.maxStack = size;
    }
    // CraftBukkit end

    // Spigot - configurable hopper checks
    @WrapOperation(method = "pushItemsTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;tryMoveItems(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/HopperBlockEntity;Ljava/util/function/BooleanSupplier;)Z"))
    private static boolean silkard$hopperCheck(Level level, BlockPos pos, BlockState state, HopperBlockEntity entity, BooleanSupplier action, Operation<Boolean> original) {
        boolean result = original.call(level, pos, state, entity, action);
        int hopperCheck = ((ContextLevel) level).silkard$spigotConfig().hopperCheck;
        if (!result && hopperCheck > 1) {
            ((MixinHopperBlockEntity) (Object) entity).setCooldown(hopperCheck);
        }
        return result;
    }

    // Spigot - configurable transfer cooldown
    @WrapOperation(method = "tryMoveItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;setCooldown(I)V"))
    private static void silkard$hopperTransfer(HopperBlockEntity entity, int cooldown, Operation<Void> original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) Level level) {
        original.call(entity, ((ContextLevel) level).silkard$spigotConfig().hopperTransfer);
    }

    // Spigot - configurable cooldown for receiving hoppers
    @WrapOperation(method = "tryMoveInItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;setCooldown(I)V"))
    private static void silkard$receivingHopperTransfer(HopperBlockEntity entity, int cooldown, Operation<Void> original) {
        int hopperTransfer = ((ContextLevel) entity.getLevel()).silkard$spigotConfig().hopperTransfer;
        original.call(entity, hopperTransfer - (HopperBlockEntity.MOVE_ITEM_SPEED - cooldown));
    }

    /**
     * @author Mgazul
     * @reason Spigot hopper amount and transfer cooldown
     */
    @Overwrite
    private static boolean ejectItems(Level level, BlockPos pos, HopperBlockEntity self) {
        Container container = getAttachedContainer(level, pos, self);
        if (container == null) {
            return false;
        }

        Direction direction = self.getBlockState().getValue(HopperBlock.FACING).getOpposite();
        if (isFullContainer(container, direction)) {
            return false;
        }

        int hopperAmount = ((ContextLevel) level).silkard$spigotConfig().hopperAmount;
        for (int slot = 0; slot < self.getContainerSize(); slot++) {
            ItemStack itemStack = self.getItem(slot);
            if (!itemStack.isEmpty()) {
                int originalCount = itemStack.getCount();
                ItemStack original = itemStack.copy();
                CraftItemStack movedItem = CraftItemStack.asCraftMirror(self.removeItem(slot, hopperAmount));

                Inventory destination;
                if (container instanceof CompoundContainer compound) {
                    destination = new CraftInventoryDoubleChest(compound);
                } else if (((ContextContainer) container).getOwner() != null) {
                    destination = ((ContextContainer) container).getOwner().getInventory();
                } else {
                    destination = new CraftInventory(container);
                }

                Inventory source = ((ContextContainer) self).getOwner() != null ? ((ContextContainer) self).getOwner().getInventory() : new CraftInventory(self);
                InventoryMoveItemEvent event = new InventoryMoveItemEvent(source, movedItem, destination, true);
                ((ContextLevel) level).getCraftServer().getPluginManager().callEvent(event);
                if (event.isCancelled()) {
                    self.setItem(slot, original);
                    ((MixinHopperBlockEntity) (Object) self).setCooldown(((ContextLevel) level).silkard$spigotConfig().hopperTransfer);
                    return false;
                }

                int movedCount = event.getItem().getAmount();
                ItemStack result = HopperBlockEntity.addItem(self, container, CraftItemStack.asNMSCopy(event.getItem()), direction);
                if (result.isEmpty()) {
                    container.setChanged();
                    return true;
                }

                itemStack.setCount(originalCount);
                itemStack.shrink(movedCount - result.getCount());
                if (originalCount <= hopperAmount) {
                    self.setItem(slot, itemStack);
                }
            }
        }

        return false;
    }

    /**
     * @author Mgazul
     * @reason Spigot hopper amount and transfer cooldown
     */
    @Overwrite
    private static boolean tryTakeInItemFromSlot(Hopper hopper, Container container, int slot, Direction direction) {
        ItemStack itemStack = container.getItem(slot);
        if (!itemStack.isEmpty() && canTakeItemFromContainer(hopper, container, itemStack, slot, direction)) {
            Level level = hopper instanceof HopperBlockEntity blockEntity ? blockEntity.getLevel() : ((Entity) hopper).level();
            int hopperAmount = ((ContextLevel) level).silkard$spigotConfig().hopperAmount;
            int originalCount = itemStack.getCount();
            ItemStack original = itemStack.copy();
            CraftItemStack movedItem = CraftItemStack.asCraftMirror(container.removeItem(slot, hopperAmount));

            Inventory source;
            if (container instanceof CompoundContainer compound) {
                source = new CraftInventoryDoubleChest(compound);
            } else if (((ContextContainer) container).getOwner() != null) {
                source = ((ContextContainer) container).getOwner().getInventory();
            } else {
                source = new CraftInventory(container);
            }

            Inventory destination = ((ContextContainer) hopper).getOwner() != null ? ((ContextContainer) hopper).getOwner().getInventory() : new CraftInventory(hopper);
            InventoryMoveItemEvent event = new InventoryMoveItemEvent(source, movedItem, destination, false);
            Bukkit.getServer().getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                container.setItem(slot, original);
                if (hopper instanceof HopperBlockEntity blockEntity) {
                    ((MixinHopperBlockEntity) (Object) blockEntity).setCooldown(((ContextLevel) level).silkard$spigotConfig().hopperTransfer);
                }
                return false;
            }

            int movedCount = event.getItem().getAmount();
            ItemStack result = HopperBlockEntity.addItem(container, hopper, CraftItemStack.asNMSCopy(event.getItem()), null);
            if (result.isEmpty()) {
                container.setChanged();
                return true;
            }

            itemStack.setCount(originalCount);
            itemStack.shrink(movedCount - result.getCount());
            if (originalCount <= hopperAmount) {
                container.setItem(slot, itemStack);
            }
        }

        return false;
    }

    // Spigot - respect the destination container stack limit
    @WrapOperation(method = "tryMoveInItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private static void silkard$limitContainerStack(Container container, int slot, ItemStack itemStack, Operation<Void> original) {
        if (!itemStack.isEmpty() && itemStack.getCount() > container.getMaxStackSize()) {
            itemStack = itemStack.split(container.getMaxStackSize());
        }
        original.call(container, slot, itemStack);
    }

    // Spigot - prevent hoppers from loading chunks
    @Inject(method = "getBlockContainer", at = @At("HEAD"), cancellable = true)
    private static void silkard$hopperChunkCheck(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Container> cir) {
        if (!((ContextLevel) level).silkard$spigotConfig().hopperCanLoadChunks && !level.hasChunkAt(pos)) {
            cir.setReturnValue(null);
        }
    }

    // CraftBukkit - InventoryPickupItemEvent
    @Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z", at = @At("HEAD"), cancellable = true)
    private static void silkard$pickupItem(Container container, ItemEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (((ContextContainer) container).getOwner() == null) {
            return;
        }
        InventoryPickupItemEvent event = new InventoryPickupItemEvent(((ContextContainer) container).getOwner().getInventory(), (org.bukkit.entity.Item) entity.getBukkitEntity());
        ((ContextLevel) entity.level()).getCraftServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    // CraftBukkit - add Bukkit remove cause
    @Redirect(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V"))
    private static void silkard$discardPickedUp(ItemEntity entity) {
        entity.discard(EntityRemoveEvent.Cause.PICKUP);
    }

    // CraftBukkit - HopperInventorySearchEvent for the destination container
    @WrapOperation(method = "getAttachedContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;getContainerAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/Container;"))
    private static Container silkard$attachedSearch(Level level, BlockPos searchPosition, Operation<Container> original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) BlockPos hopperPos) {
        Container inventory = original.call(level, searchPosition);
        CraftInventory craftInventory = null;
        if (inventory != null) {
            craftInventory = new CraftInventory(inventory);
        }
        HopperInventorySearchEvent event = new HopperInventorySearchEvent(craftInventory, HopperInventorySearchEvent.ContainerType.DESTINATION, CraftBlock.at(level, hopperPos), CraftBlock.at(level, searchPosition));
        Bukkit.getServer().getPluginManager().callEvent(event);
        return event.getInventory() == null ? null : ((CraftInventory) event.getInventory()).getInventory();
    }

    // CraftBukkit - HopperInventorySearchEvent for the source container
    @WrapOperation(method = "getSourceContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;getContainerAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;DDD)Lnet/minecraft/world/Container;"))
    private static Container silkard$sourceSearch(Level level, BlockPos pos, BlockState state, double x, double y, double z, Operation<Container> original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.world.level.block.entity.Hopper hopper) {
        Container inventory = original.call(level, pos, state, x, y, z);
        BlockPos hopperPos = BlockPos.containing(hopper.getLevelX(), hopper.getLevelY(), hopper.getLevelZ());
        CraftInventory craftInventory = null;
        if (inventory != null) {
            craftInventory = new CraftInventory(inventory);
        }
        HopperInventorySearchEvent event = new HopperInventorySearchEvent(craftInventory, HopperInventorySearchEvent.ContainerType.SOURCE, CraftBlock.at(level, hopperPos), CraftBlock.at(level, hopperPos.above()));
        Bukkit.getServer().getPluginManager().callEvent(event);
        return event.getInventory() == null ? null : ((CraftInventory) event.getInventory()).getInventory();
    }
}
