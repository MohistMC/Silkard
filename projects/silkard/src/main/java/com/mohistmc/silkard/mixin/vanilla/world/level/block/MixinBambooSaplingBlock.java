package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BambooSaplingBlock.class)
public class MixinBambooSaplingBlock {

    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int silkard$bambooGrowth(RandomSource random, int bound, BlockState state, ServerLevel level, BlockPos pos, RandomSource tickRandom) {
        int modifier = ((ContextLevel) level).silkard$spigotConfig().bambooModifier;
        return random.nextFloat() < modifier / (100.0F * bound) ? 0 : 1;
    }

    @Redirect(method = "growBamboo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean silkard$growBamboo(Level instance, BlockPos pos, BlockState state, Level level, BlockPos blockPos) {
        return CraftEventFactory.handleBlockSpreadEvent(level, blockPos, pos, state, 3);
    }
}
