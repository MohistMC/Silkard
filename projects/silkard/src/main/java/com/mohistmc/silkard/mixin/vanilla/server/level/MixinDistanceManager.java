package com.mohistmc.silkard.mixin.vanilla.server.level;

import com.mohistmc.silkard.injected.server.level.ContextChunkHolder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import java.util.Set;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(DistanceManager.class)
public class MixinDistanceManager {

    @Shadow
    @Final
    protected Set<ChunkHolder> chunksToUpdateFutures;

    @Shadow
    @Final
    private Long2ObjectMap<ObjectSet<ServerPlayer>> playersPerChunk;

    // SPIGOT-7780: call all chunk unload events before updateHighestAllowedStatus
    @Inject(method = "updateChunkFutures", at = @At(value = "INVOKE", target = "Ljava/util/Set;isEmpty()Z", shift = At.Shift.AFTER))
    private void silkard$callUnloadEvents(ChunkMap chunkmap, CallbackInfoReturnable<Boolean> cir) {
        for (ChunkHolder chunkholder : this.chunksToUpdateFutures) {
            ((ContextChunkHolder) chunkholder).callEventIfUnloading(chunkmap);
        }
    }

    // SPIGOT-6208
    @Inject(method = "removePlayer", at = @At("HEAD"), cancellable = true)
    private void silkard$removePlayer(SectionPos pos, ServerPlayer player, CallbackInfo ci) {
        if (this.playersPerChunk.get(pos.chunk().pack()) == null) {
            ci.cancel();
        }
    }
}
