package com.mohistmc.silkard.mixin.vanilla.world.entity.monster;

import com.mohistmc.silkard.injected.world.entity.monster.cubemob.ContextSlime;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import com.mohistmc.silkard.injected.world.level.ContextLevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(Slime.class)
public class MixinSlime implements ContextSlime {

    @Redirect(method = "checkSlimeSpawnRules", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldgenRandom;seedSlimeChunk(IIJJ)Lnet/minecraft/util/RandomSource;"))
    private static RandomSource silkard$slimeSeed(int x, int z, long seed, long salt, EntityType<Slime> type, LevelAccessor level,
                                                   EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        int slimeSeed = ((ContextLevel) ((ContextLevelAccessor) level).getMinecraftWorld()).silkard$spigotConfig().slimeSeed;
        return WorldgenRandom.seedSlimeChunk(x, z, seed, slimeSeed);
    }

    @Unique
    public boolean canWander;

    @Override
    public boolean canWander() {
        return canWander;
    }

    @Override
    public void setWander(boolean canWander) {
        this.canWander = canWander;
    }
}
