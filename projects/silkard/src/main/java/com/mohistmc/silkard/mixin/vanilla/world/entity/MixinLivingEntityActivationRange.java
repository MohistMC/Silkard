package com.mohistmc.silkard.mixin.vanilla.world.entity;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityActivationRange extends MixinEntity {

    @Shadow
    protected int noActionTime;

    @Override
    public void inactiveTick() {
        super.inactiveTick();
        this.noActionTime++;
    }
}
