package com.mohistmc.silkard.mixin.vanilla.server.network;

import com.mohistmc.silkard.injected.network.ContextConnection;
import com.mohistmc.silkard.injected.server.ContextMinecraftServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Mgazul
 * @date 2026/10/30
 */
@Mixin(ServerHandshakePacketListenerImpl.class)
public class MixinServerHandshakePacketListenerImpl {

    @Unique
    private static final Map<InetAddress, Long> silkard$throttleTracker = new HashMap<>();

    @Unique
    private static int silkard$throttleCounter = 0;

    @Unique
    private static final com.google.gson.Gson silkard$GSON = new com.google.gson.Gson();

    @Unique
    private static final java.util.regex.Pattern silkard$HOST_PATTERN = java.util.regex.Pattern.compile("[0-9a-f\\.:]{0,45}");

    @Shadow
    @Final
    private Connection connection;

    @Shadow
    @Final
    private MinecraftServer server;

    // CraftBukkit start - set hostname
    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void silkard$hostname(ClientIntentionPacket packet, CallbackInfo ci) {
        ((ContextConnection) (Object) this.connection).silkard$setHostName(packet.hostName() + ":" + packet.port());
    }

    // CraftBukkit start - connection throttle
    @Inject(method = "beginLogin", at = @At("HEAD"), cancellable = true)
    private void silkard$throttle(ClientIntentionPacket packet, boolean transfer, CallbackInfo ci) {
        try {
            long currentTime = System.currentTimeMillis();
            long connectionThrottle = ((ContextMinecraftServer) (Object) this.server).silkard$server().getConnectionThrottle();
            InetAddress address = ((InetSocketAddress) this.connection.getRemoteAddress()).getAddress();

            synchronized (silkard$throttleTracker) {
                if (silkard$throttleTracker.containsKey(address) && !"127.0.0.1".equals(address.getHostAddress()) && currentTime - silkard$throttleTracker.get(address) < connectionThrottle) {
                    silkard$throttleTracker.put(address, currentTime);
                    Component message = Component.literal("Connection throttled! Please wait before reconnecting.");
                    this.connection.send(new ClientboundLoginDisconnectPacket(message));
                    this.connection.disconnect(message);
                    ci.cancel();
                    return;
                }

                silkard$throttleTracker.put(address, currentTime);
                silkard$throttleCounter++;
                if (silkard$throttleCounter > 200) {
                    silkard$throttleCounter = 0;
                    silkard$throttleTracker.entrySet().removeIf(entry -> entry.getValue() > connectionThrottle);
                }
            }
        } catch (Throwable throwable) {
            org.apache.logging.log4j.LogManager.getLogger().debug("Failed to check connection throttle", throwable);
        }
    }
    // CraftBukkit end

    // Spigot start - BungeeCord IP forwarding
    @Inject(method = "beginLogin", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/network/Connection;setupInboundProtocol(Lnet/minecraft/network/ProtocolInfo;Lnet/minecraft/network/PacketListener;)V"))
    private void silkard$proxySupport(ClientIntentionPacket packet, boolean transfer, CallbackInfo ci) {
        String[] split = packet.hostName().split("\00");
        ContextConnection context = (ContextConnection) this.connection;
        if (org.spigotmc.SpigotConfig.bungee) {
            if ((split.length == 3 || split.length == 4) && silkard$HOST_PATTERN.matcher(split[1]).matches()) {
                int port = ((InetSocketAddress) this.connection.getRemoteAddress()).getPort();
                context.silkard$setHostName(split[0]);
                this.connection.address = new InetSocketAddress(split[1], port);
                context.silkard$setSpoofedUUID(com.mojang.util.UndashedUuid.fromStringLenient(split[2]));
            } else {
                Component message = Component.literal("If you wish to use IP forwarding, please enable it in your BungeeCord config as well!");
                this.connection.send(new ClientboundLoginDisconnectPacket(message));
                this.connection.disconnect(message);
                ci.cancel();
                return;
            }
            if (split.length == 4) {
                context.silkard$setSpoofedProfile(silkard$GSON.fromJson(split[3], com.mojang.authlib.properties.Property[].class));
            }
        } else if ((split.length == 3 || split.length == 4) && silkard$HOST_PATTERN.matcher(split[1]).matches()) {
            Component message = Component.literal("Unknown data in login hostname, did you forget to enable BungeeCord in spigot.yml?");
            this.connection.send(new ClientboundLoginDisconnectPacket(message));
            this.connection.disconnect(message);
            ci.cancel();
        }
    }
    // Spigot end
}
