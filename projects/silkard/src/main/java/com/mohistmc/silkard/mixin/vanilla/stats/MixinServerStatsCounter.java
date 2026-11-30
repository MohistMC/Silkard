package com.mohistmc.silkard.mixin.vanilla.stats;

import java.nio.file.Path;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.player.Player;
import org.spigotmc.SpigotConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerStatsCounter.class)
public abstract class MixinServerStatsCounter extends StatsCounter {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void silkard$initForcedStats(MinecraftServer server, Path file, CallbackInfo ci) {
        // Spigot start
        for (Map.Entry<Identifier, Integer> entry : SpigotConfig.forcedStats.entrySet()) {
            Stat<Identifier> wrapper = Stats.CUSTOM.get(entry.getKey());
            this.stats.put(wrapper, entry.getValue().intValue());
        }
        // Spigot end
    }

    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void silkard$disableStatSaving(CallbackInfo ci) {
        if (SpigotConfig.disableStatSaving) {
            ci.cancel();
        }
    }

    @Inject(method = "setValue", at = @At("HEAD"), cancellable = true)
    private void silkard$disableStatSaving(Player player, Stat<?> stat, int count, CallbackInfo ci) {
        if (SpigotConfig.disableStatSaving) {
            ci.cancel();
        }
    }
}
