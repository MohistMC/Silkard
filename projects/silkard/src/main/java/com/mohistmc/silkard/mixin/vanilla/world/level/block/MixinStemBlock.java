package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * @author Mgazul
 * @date 2026/10/24
 */
@Mixin(net.minecraft.world.level.block.StemBlock.class)
public class MixinStemBlock {

    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int silkard$stemRate(RandomSource random, int bound, BlockState state, ServerLevel level, BlockPos pos, RandomSource tickRandom) {
        org.spigotmc.SpigotWorldConfig config = ((ContextLevel) level).silkard$spigotConfig();
        int modifier = (Object) this == Blocks.PUMPKIN_STEM ? config.pumpkinModifier : config.melonModifier;
        return random.nextFloat() < modifier / (100.0F * bound) ? 0 : 1;
    }

    // CraftBukkit start - BlockGrowEvent
    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean silkard$stemAgeGrowth(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        return CraftEventFactory.handleBlockGrowEvent(level, pos, state, flags);
    }

    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean silkard$stemFruitGrowth(ServerLevel level, BlockPos pos, BlockState state) {
        return CraftEventFactory.handleBlockGrowEvent(level, pos, state);
    }
    // CraftBukkit end
}
