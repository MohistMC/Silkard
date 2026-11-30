package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SugarCaneBlock.class)
public class MixinSugarCaneBlock {

    @ModifyExpressionValue(method = "randomTick", at = @At(value = "CONSTANT", args = "intValue=15"))
    private int silkard$caneGrowth(int original, BlockState state, ServerLevel level, BlockPos pos, RandomSource random,
                                   @Local(index = 6) int age, @Share("caneModifier") LocalIntRef modifier) {
        int value = ((ContextLevel) level).silkard$spigotConfig().caneModifier;
        modifier.set(value);
        boolean grow = age >= original || (value != 100 && random.nextFloat() < value / 1600.0F);
        return grow ? age : age ^ 1;
    }

    @Inject(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;", ordinal = 1), cancellable = true)
    private void silkard$caneAge(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci,
                                 @Share("caneModifier") LocalIntRef modifier) {
        int value = modifier.get();
        if (value != 100 && random.nextFloat() >= value / 1600.0F) {
            ci.cancel();
        }
    }

    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean silkard$randomTick(ServerLevel instance, BlockPos pos, BlockState state, BlockState state1, ServerLevel level, BlockPos blockPos) {
        return CraftEventFactory.handleBlockGrowEvent(level, pos, state);
    }
}
