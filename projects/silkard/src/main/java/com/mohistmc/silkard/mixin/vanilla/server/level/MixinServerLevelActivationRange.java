package com.mohistmc.silkard.mixin.vanilla.server.level;

import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spigotmc.ActivationRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class MixinServerLevelActivationRange {

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/entity/EntityTickList;forEach(Ljava/util/function/Consumer;)V"))
    private void silkard$activateEntities(BooleanSupplier haveTime, CallbackInfo ci) {
        ActivationRange.activateEntities((ServerLevel) (Object) this);
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void silkard$inactiveEntityTick(Entity entity, CallbackInfo ci) {
        if (!ActivationRange.checkIfActive(entity)) {
            entity.tickCount++;
            ((ContextEntity) entity).inactiveTick();
            ci.cancel();
        }
    }
}
