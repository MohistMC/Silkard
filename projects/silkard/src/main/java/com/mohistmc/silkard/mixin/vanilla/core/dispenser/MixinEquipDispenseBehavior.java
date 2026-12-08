package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.EquipDispenseBehavior;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(EquipDispenseBehavior.class)
public class MixinEquipDispenseBehavior {

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseArmorEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        List<LivingEntity> entities = source.level().getEntitiesOfClass(LivingEntity.class, new AABB(pos), entity -> entity.canEquipWithDispenser(dispensed));
        if (entities.isEmpty()) {
            return DispenseBehavior.DispenseResult.failure();
        }

        LivingEntity target = entities.getFirst();
        EquipmentSlot slot = target.getEquipmentSlotForItem(dispensed);
        ItemStack equip = dispensed.split(1);

        // CraftBukkit start
        Level level = source.level();
        CraftItemStack craftItem = CraftItemStack.asCraftMirror(equip);

        BlockDispenseArmorEvent event = new BlockDispenseArmorEvent(org.bukkit.craftbukkit.block.CraftBlock.at(level, source.pos()), craftItem.clone(), (org.bukkit.craftbukkit.entity.CraftLivingEntity) target.getBukkitEntity());
        level.getCraftServer().getPluginManager().callEvent(event);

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

        target.setItemSlot(slot, equip);
        if (target instanceof Mob targetMob) {
            targetMob.setGuaranteedDrop(slot);
            targetMob.setPersistenceRequired();
        }

        return DispenseBehavior.DispenseResult.success(dispensed);
    }
}
