package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.phys.BlockHitResult;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Mgazul
 * @date 2026/12/9
 */
@Mixin(SpeleothemBlock.class)
public class MixinSpeleothemBlock {

    @Unique
    private static final ThreadLocal<Deque<BlockPos>> silkard$spreadSources = ThreadLocal.withInitial(ArrayDeque::new);

    // CraftBukkit - keep the block in the damage source so plugins get the stalagmite location
    @Redirect(method = "fallOnDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSources;stalagmite()Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource silkard$stalagmiteDamage(DamageSources sources, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return sources.stalagmite().directBlock(level, pos);
    }

    // CraftBukkit - EntityChangeBlockEvent for tridents breaking speleothems
    @Inject(method = "onProjectileHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;Z)Z"), cancellable = true)
    private void silkard$tridentBreak(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci, @Local(ordinal = 0) BlockPos pos) {
        if (!CraftEventFactory.callEntityChangeBlockEvent(projectile, pos, Blocks.AIR.defaultBlockState())) {
            ci.cancel();
        }
    }

    // CraftBukkit - BlockSpreadEvent on growth
    @Inject(method = "grow", at = @At("HEAD"))
    private void silkard$pushGrowSource(net.minecraft.server.level.ServerLevel level, BlockPos growFromPos, Direction growToDirection, CallbackInfo ci) {
        silkard$spreadSources.get().push(growFromPos);
    }

    @Inject(method = "grow", at = @At("RETURN"))
    private void silkard$popGrowSource(net.minecraft.server.level.ServerLevel level, BlockPos growFromPos, Direction growToDirection, CallbackInfo ci) {
        silkard$spreadSources.get().poll();
    }

    @Inject(method = "createMergedTips", at = @At("HEAD"))
    private void silkard$pushTipSource(BlockState tipState, LevelAccessor level, BlockPos tipPos, CallbackInfo ci) {
        silkard$spreadSources.get().push(tipPos);
    }

    @Inject(method = "createMergedTips", at = @At("RETURN"))
    private void silkard$popTipSource(BlockState tipState, LevelAccessor level, BlockPos tipPos, CallbackInfo ci) {
        silkard$spreadSources.get().poll();
    }

    @Redirect(method = "createSpeleothem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean silkard$blockSpread(LevelAccessor level, BlockPos pos, BlockState state) {
        Deque<BlockPos> sources = silkard$spreadSources.get();
        BlockPos source = sources.peek();
        return CraftEventFactory.handleBlockSpreadEvent(level, source != null ? source : pos, pos, state, 3);
    }
}
