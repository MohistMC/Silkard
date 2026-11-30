package com.mohistmc.silkard.mixin.vanilla.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GrowingPlantHeadBlock.class)
public class MixinGrowingPlantHeadBlock {

    @ModifyExpressionValue(method = "randomTick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/GrowingPlantHeadBlock;growPerTickProbability:D"))
    private double silkard$plantRate(double original, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        org.spigotmc.SpigotWorldConfig config = ((ContextLevel) level).silkard$spigotConfig();
        int modifier;
        if ((Object) this == Blocks.KELP) {
            modifier = config.kelpModifier;
        } else if ((Object) this == Blocks.TWISTING_VINES) {
            modifier = config.twistingVinesModifier;
        } else if ((Object) this == Blocks.WEEPING_VINES) {
            modifier = config.weepingVinesModifier;
        } else {
            modifier = config.caveVinesModifier;
        }
        return modifier / 100.0D * original;
    }

    @Redirect(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean silkard$randomTick(ServerLevel instance, BlockPos pos, BlockState state, BlockState state1, ServerLevel level, BlockPos blockPos) {
        return CraftEventFactory.handleBlockSpreadEvent(level, blockPos, pos, state);
    }
}
