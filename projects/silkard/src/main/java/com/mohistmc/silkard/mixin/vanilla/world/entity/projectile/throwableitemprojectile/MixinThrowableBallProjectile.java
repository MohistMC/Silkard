package com.mohistmc.silkard.mixin.vanilla.world.entity.projectile.throwableitemprojectile;

import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableBallProjectile;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(ThrowableBallProjectile.class)
public class MixinThrowableBallProjectile {

    @Redirect(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/throwableitemprojectile/ThrowableBallProjectile;discard()V"))
    private void silkard$discard(ThrowableBallProjectile projectile) {
        ((ContextEntity) projectile).discard(EntityRemoveEvent.Cause.HIT);
    }
}
