package com.mohistmc.silkard.mixin.vanilla.core.dispenser;

import com.mohistmc.silkard.bukkit.DispenseEventHooks;
import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.ShootProjectileDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.projectiles.CraftBlockProjectileSource;
import org.bukkit.event.block.BlockDispenseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ShootProjectileDispenseBehavior.class)
public abstract class MixinShootProjectileDispenseBehavior {

    @Shadow
    public abstract Vec3 offset();

    @Shadow
    public abstract double scale();

    @Shadow
    public abstract float uncertainty();

    @Shadow
    public abstract float power();

    /**
     * @author Mgazul
     * @reason CraftBukkit - BlockDispenseEvent
     */
    @Overwrite
    public DispenseBehavior.DispenseResult execute(BlockSource source, ItemStack dispensed) {
        ServerLevel level = source.level();
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        Position position = DispenserBlock.getDispensePosition(source, this.scale(), this.offset());
        if (dispensed.getItem() instanceof ProjectileItem projectileItem) {
            // CraftBukkit start
            ItemStack itemstack1 = dispensed.split(1);
            CraftItemStack craftItem = CraftItemStack.asCraftMirror(itemstack1);

            BlockDispenseEvent event = DispenseEventHooks.callBlockDispenseEvent(level, source, itemstack1, new org.bukkit.util.Vector(direction.getStepX(), direction.getStepY(), direction.getStepZ()));
            if (event.isCancelled()) {
                dispensed.grow(1);
                return DispenseBehavior.DispenseResult.stoppingFailure();
            }

            if (!event.getItem().equals(craftItem)) {
                dispensed.grow(1);
                DispenseEventHooks.chain(CraftItemStack.asNMSCopy(event.getItem()));
                return DispenseBehavior.DispenseResult.stoppingFailure();
            }

            // SPIGOT-7923: Avoid create projectiles with empty item
            if (!itemstack1.isEmpty()) {
                Projectile projectile = Projectile.spawnProjectileUsingShoot(projectileItem.asProjectile(level, position, itemstack1, direction), level, itemstack1, event.getVelocity().getX(), event.getVelocity().getY(), event.getVelocity().getZ(), this.power(), this.uncertainty());
                ((ContextEntity) projectile).silkard_projectileSource(new CraftBlockProjectileSource(source.blockEntity()));
            }
            // dispensed.shrink(1); // CraftBukkit - Handled during event processing
            // CraftBukkit end
            return DispenseBehavior.DispenseResult.success(dispensed);
        } else {
            return DispenseBehavior.DispenseResult.failure();
        }
    }
}
