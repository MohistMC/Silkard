package com.mohistmc.silkard.mixin.vanilla.server.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mohistmc.silkard.injected.server.network.ContextServerLoginPacketListenerImpl;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.util.crypto.SessionKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * @author Mgazul
 * @date 2026/12/9
 */
@Mixin(targets = "net.minecraft.server.network.ServerLoginPacketListenerImpl$1")
public class MixinServerLoginPacketListenerImplThread {

    // CraftBukkit - fire pre-login events on the authenticator thread
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;applyConnectionEncryption(Lcom/mojang/authlib/GameProfile;Lnet/minecraft/util/crypto/SessionKeys;)V"))
    private void silkard$preLoginEvents(ServerLoginPacketListenerImpl listener, GameProfile profile, SessionKeys keys, Operation<Void> original) {
        ContextServerLoginPacketListenerImpl context = (ContextServerLoginPacketListenerImpl) listener;
        if (!context.silkard$connection().isConnected()) {
            return;
        }
        try {
            context.callPlayerPreLoginEvents(profile);
        } catch (Exception ex) {
            context.disconnect("Failed to verify username!");
            MinecraftServer.LOGGER.warn("Exception verifying {}", profile.name(), ex);
            return;
        }
        if (context.silkard$connection().isConnected()) {
            original.call(listener, profile, keys);
        }
    }
}
