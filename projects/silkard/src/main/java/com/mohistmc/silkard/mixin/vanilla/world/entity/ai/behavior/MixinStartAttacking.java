package com.mohistmc.silkard.mixin.vanilla.world.entity.ai.behavior;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.entity.EntityTargetEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Mgazul
 * @date 2026/10/24
 */
@Mixin(StartAttacking.class)
public class MixinStartAttacking {

    // CraftBukkit - EntityTargetEvent
    @Inject(method = "lambda$create$3", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/declarative/MemoryAccessor;set(Ljava/lang/Object;)V"), cancellable = true)
    private static void silkard$targetEvent(StartAttacking.StartAttackingCondition condition, StartAttacking.TargetFinder finder, MemoryAccessor attackTarget, MemoryAccessor cantReachSince, net.minecraft.server.level.ServerLevel level, Mob body, long timestamp, CallbackInfoReturnable<Boolean> cir, @Local LivingEntity targetEntity) {
        EntityTargetEvent event = CraftEventFactory.callEntityTargetLivingEvent(body, targetEntity, (targetEntity instanceof net.minecraft.server.level.ServerPlayer) ? EntityTargetEvent.TargetReason.CLOSEST_PLAYER : EntityTargetEvent.TargetReason.CLOSEST_ENTITY);
        if (event.isCancelled()) {
            cir.setReturnValue(false);
            return;
        }
        if (event.getTarget() == null) {
            attackTarget.erase();
            cir.setReturnValue(true);
            return;
        }
        attackTarget.set(((CraftLivingEntity) event.getTarget()).getHandle());
        cantReachSince.erase();
        cir.setReturnValue(true);
    }
}
