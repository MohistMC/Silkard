package com.mohistmc.silkard.mixin.vanilla.world.item;

import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(EnderEyeItem.class)
public class MixinEnderEyeItem {

    @Redirect(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;globalLevelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void silkard$endPortalSound(Level level, int eventId, BlockPos pos, int data) {
        ServerLevel serverLevel = (ServerLevel) level;
        int viewDistance = serverLevel.getCraftServer().getViewDistance() * 16;
        int soundRadius = ((ContextLevel) level).silkard$spigotConfig().endPortalSoundRadius;
        for (ServerPlayer player : serverLevel.getServer().getPlayerList().players) {
            double deltaX = pos.getX() - player.getX();
            double deltaZ = pos.getZ() - player.getZ();
            double distanceSquared = deltaX * deltaX + deltaZ * deltaZ;
            if (soundRadius > 0 && distanceSquared > (double) soundRadius * soundRadius) {
                continue;
            }
            if (distanceSquared > viewDistance * viewDistance) {
                double deltaLength = Math.sqrt(distanceSquared);
                double relativeX = player.getX() + deltaX / deltaLength * viewDistance;
                double relativeZ = player.getZ() + deltaZ / deltaLength * viewDistance;
                player.connection.send(new ClientboundLevelEventPacket(eventId, new BlockPos((int) relativeX, pos.getY(), (int) relativeZ), data, true));
            } else {
                player.connection.send(new ClientboundLevelEventPacket(eventId, pos, data, true));
            }
        }
    }
}
