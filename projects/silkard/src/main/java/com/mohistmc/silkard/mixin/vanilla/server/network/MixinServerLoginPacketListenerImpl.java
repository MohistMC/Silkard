package com.mohistmc.silkard.mixin.vanilla.server.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mohistmc.silkard.injected.server.ContextMinecraftServer;
import com.mohistmc.silkard.injected.network.ContextConnection;
import com.mohistmc.silkard.injected.server.network.ContextServerCommonPacketListenerImpl;
import com.mohistmc.silkard.injected.server.network.ContextServerLoginPacketListenerImpl;
import com.mohistmc.silkard.injected.server.players.ContextPlayerList;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.Waitable;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerPreLoginEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLoginPacketListenerImpl.class)
public class MixinServerLoginPacketListenerImpl implements ContextServerLoginPacketListenerImpl, CraftPlayer.TransferCookieConnection, PacketProcessor.Handler {

    // @formatter:off
    @Shadow
    @Final
    private MinecraftServer server;
    @Shadow
    @Final
    private Connection connection;
    @Shadow
    private boolean transferred;
    @Shadow
    @Final
    private java.util.OptionalInt requestedCompressionThreshold;
    @Shadow
    private void finishLoginAndWaitForClient(GameProfile gameProfile) {
        throw new AssertionError();
    }
    // @formatter:on

    @Unique
    private ServerPlayer silkard$player;

    @Unique
    private GameProfile silkard$loginProfile;

    @Unique
    private boolean silkard$waitingCookies;

    @Unique
    private boolean silkard$loginRejected;

    @Unique
    private Component silkard$kickMessage;

    @Unique
    private static final java.util.regex.Pattern silkard$PROP_PATTERN = java.util.regex.Pattern.compile("\\w{0,16}");

    @Override
    public Connection silkard$connection() {
        return this.connection;
    }

    @Override
    public boolean isTransferred() {
        return this.transferred;
    }

    @Override
    public ConnectionProtocol getProtocol() {
        return ConnectionProtocol.LOGIN;
    }

    @Override
    public void sendPacket(Packet<?> packet) {
        this.connection.send(packet);
    }

    @Override
    public void kickPlayer(Component reason) {
        ((ServerLoginPacketListenerImpl) (Object) this).disconnect(reason);
    }

    @Override
    public void silkard$setKickMessage(Component component) {
        this.silkard$kickMessage = component;
    }

    @Override
    public Component silkard$kickMessage() {
        return this.silkard$kickMessage;
    }

    @Override
    public void disconnect(String s) {
        ((ServerLoginPacketListenerImpl) (Object) this).disconnect(Component.literal(s));
    }

    @Override
    public void callPlayerPreLoginEvents(GameProfile gameprofile) throws Exception {
        String playerName = gameprofile.name();
        java.net.InetAddress address = ((java.net.InetSocketAddress) this.connection.getRemoteAddress()).getAddress();
        UUID uniqueId = gameprofile.id();
        final CraftServer server = ((ContextMinecraftServer) this.server).silkard$server();

        AsyncPlayerPreLoginEvent asyncEvent = new AsyncPlayerPreLoginEvent(playerName, address, uniqueId, this.transferred);
        server.getPluginManager().callEvent(asyncEvent);

        if (PlayerPreLoginEvent.getHandlerList().getRegisteredListeners().length != 0) {
            final PlayerPreLoginEvent event = new PlayerPreLoginEvent(playerName, address, uniqueId);
            if (asyncEvent.getResult() != PlayerPreLoginEvent.Result.ALLOWED) {
                event.disallow(asyncEvent.getResult(), asyncEvent.getKickMessage());
            }
            Waitable<PlayerPreLoginEvent.Result> waitable = new Waitable<PlayerPreLoginEvent.Result>() {
                @Override
                protected PlayerPreLoginEvent.Result evaluate() {
                    server.getPluginManager().callEvent(event);
                    return event.getResult();
                }
            };

            ((ContextMinecraftServer) this.server).silkard_processQueue().add(waitable);
            if (waitable.get() != PlayerPreLoginEvent.Result.ALLOWED) {
                disconnect(event.getKickMessage());
                return;
            }
        } else if (asyncEvent.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            disconnect(asyncEvent.getKickMessage());
        }
    }

    // CraftBukkit - offline mode: run the blocking pre-login events off the netty thread
    @WrapOperation(method = "handleHello",
        at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;startOfflineClientVerification(Lcom/mojang/authlib/GameProfile;)V"))
    private void silkard$offlineLogin(ServerLoginPacketListenerImpl self, GameProfile gameprofile, Operation<Void> original) {
        GameProfile profile = silkard$forwardedProfile(gameprofile);
        Thread thread = new Thread("User Authenticator") {

            @Override
            public void run() {
                try {
                    callPlayerPreLoginEvents(profile);
                    MinecraftServer.LOGGER.info("UUID of player {} is {}", profile.name(), profile.id());
                    original.call(self, profile);
                } catch (Exception ex) {
                    disconnect("Failed to verify username!");
                    MinecraftServer.LOGGER.warn("Exception verifying {}", profile.name(), ex);
                }
            }
        };

        thread.start();
    }

    @Unique
    private GameProfile silkard$forwardedProfile(GameProfile original) {
        if (!org.spigotmc.SpigotConfig.bungee) {
            return original;
        }
        ContextConnection context = (ContextConnection) this.connection;
        UUID uuid = context.silkard$spoofedUUID() != null ? context.silkard$spoofedUUID() : original.id();
        com.google.common.collect.LinkedListMultimap<String, com.mojang.authlib.properties.Property> properties = com.google.common.collect.LinkedListMultimap.create();
        if (context.silkard$spoofedProfile() != null) {
            for (com.mojang.authlib.properties.Property property : context.silkard$spoofedProfile()) {
                if (silkard$PROP_PATTERN.matcher(property.name()).matches()) {
                    properties.put(property.name(), property);
                }
            }
        }
        return new GameProfile(uuid, original.name(), new com.mojang.authlib.properties.PropertyMap(properties));
    }

    // CraftBukkit - fire PlayerLoginEvent and defer login until requested cookies arrive
    @Inject(method = "verifyLoginAndFinishConnectionSetup", at = @At("HEAD"), cancellable = true)
    private void silkard$verifyLogin(GameProfile profile, CallbackInfo ci) {
        ci.cancel();
        if (this.silkard$player != null || this.silkard$waitingCookies || this.silkard$loginRejected) {
            return;
        }
        this.silkard$player = ((ContextPlayerList) this.server.getPlayerList()).canPlayerLogin((ServerLoginPacketListenerImpl) (Object) this, profile);

        if (this.silkard$player == null) {
            this.silkard$loginRejected = true;
            Component kick = this.silkard$kickMessage;
            ((ServerLoginPacketListenerImpl) (Object) this).disconnect(kick == null ? Component.empty() : kick);
            return;
        }
        this.silkard$loginProfile = profile;
        if (this.silkard$player.getBukkitEntity().isAwaitingCookies()) {
            this.silkard$waitingCookies = true;
            return;
        }
        silkard$finishLogin(profile);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void silkard$cookiesDone(CallbackInfo ci) {
        if (this.silkard$waitingCookies && this.silkard$player != null && !this.silkard$player.getBukkitEntity().isAwaitingCookies()) {
            this.silkard$waitingCookies = false;
            silkard$finishLogin(this.silkard$loginProfile);
        }
    }

    @Unique
    private void silkard$finishLogin(GameProfile profile) {
        if (this.requestedCompressionThreshold.isPresent()) {
            this.connection.send(new net.minecraft.network.protocol.login.ClientboundSetupCompressionPacket(this.requestedCompressionThreshold.getAsInt()));
        }
        this.finishLoginAndWaitForClient(profile);
    }

    // CraftBukkit - run on the server thread
    @Inject(method = "handleLoginAcknowledgement", at = @At("HEAD"))
    private void silkard$ensureLoginAckThread(ServerboundLoginAcknowledgedPacket packet, CallbackInfo ci) {
        PacketUtils.ensureRunningOnSameThread(packet, (ServerLoginPacketListenerImpl & PacketProcessor.Handler) (Object) this, this.server.packetProcessor());
    }

    // CraftBukkit - plugin cookie handling
    @Inject(method = "handleCookieResponse", at = @At("HEAD"), cancellable = true)
    private void silkard$cookieResponse(ServerboundCookieResponsePacket packet, CallbackInfo ci) {
        PacketUtils.ensureRunningOnSameThread(packet, (ServerLoginPacketListenerImpl & PacketProcessor.Handler) (Object) this, this.server.packetProcessor());
        if (this.silkard$player != null && this.silkard$player.getBukkitEntity().handleCookieResponse(packet)) {
            ci.cancel();
        }
    }

    // CraftBukkit - carry the already-created player into the configuration phase
    @Inject(method = "handleLoginAcknowledgement", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerConfigurationPacketListenerImpl;startConfiguration()V", shift = At.Shift.BEFORE))
    private void silkard$attachPlayerToConfiguration(ServerboundLoginAcknowledgedPacket packet, CallbackInfo ci, @Local(ordinal = 0) ServerConfigurationPacketListenerImpl listener) {
        ((ContextServerCommonPacketListenerImpl) listener).silkard$setPlayer(this.silkard$player);
    }

    @Override
    public void onPacketError(Packet<?> packet, Exception cause) throws net.minecraft.ReportedException {
        this.server.reportPacketHandlingException(cause, packet.type());
        this.connection.disconnect(Connection.PACKET_HANDLER_ERROR_DISCONNECT_REASON);
    }
}
