package com.mohistmc.silkard.mixin.vanilla.commands;

import com.mohistmc.silkard.injected.server.ContextMinecraftServer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.command.BukkitCommandWrapper;
import org.bukkit.craftbukkit.command.CraftCommandMap;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(SuggestionBox.class)
public abstract class MixinSuggestionBox {

    @Shadow
    @Final
    private static ClientboundCommandsPacket.NodeInspector<PermissionSetSupplier> COMMAND_NODE_INSPECTOR;

    /**
     * @author Mgazul
     * @reason CraftBukkit - PlayerCommandSendEvent + vanilla command merge
     */
    @Overwrite
    public ClientboundCommandsPacket toPacket(ServerPlayer player) {
        // CraftBukkit start
        if (org.spigotmc.SpigotConfig.tabComplete < 0) {
            return new ClientboundCommandsPacket(new RootCommandNode<SuggestionContext>(), COMMAND_NODE_INSPECTOR); // Spigot
        }

        Map<CommandNode<SuggestionContext>, CommandNode<SuggestionContext>> map = new IdentityHashMap<>(); // Use identity to prevent aliasing issues
        RootCommandNode<SuggestionContext> vanillaRoot = new RootCommandNode<>();

        Commands vanillaCommands = ((ContextMinecraftServer) player.level().getServer()).vanillaCommandDispatcher();
        CommandDispatcher<SuggestionContext> vanillaDispatcher = (CommandDispatcher<SuggestionContext>) ((MixinCommands.CommandBoxAccessor) (Object) vanillaCommands.suggestionBox()).silkard$dispatcher();
        RootCommandNode<SuggestionContext> vanilla = vanillaDispatcher.getRoot();
        map.put(vanilla, vanillaRoot);
        silkard$fillUsableCommands(vanilla, vanillaRoot, new ServerPlayerSuggestionContext(player), map);

        // Now build the global commands in a second pass
        CommandDispatcher<SuggestionContext> dispatcher = (CommandDispatcher<SuggestionContext>) ((MixinCommands.CommandBoxAccessor) (Object) this).silkard$dispatcher();
        RootCommandNode<SuggestionContext> root = new RootCommandNode<>();
        map.put(dispatcher.getRoot(), root);
        silkard$fillUsableCommands(dispatcher.getRoot(), root, new ServerPlayerSuggestionContext(player), map);

        // CraftBukkit - client parses the typed command against this tree, anything missing renders red
        CraftServer craftServer = ((ContextMinecraftServer) player.level().getServer()).silkard$server();
        if (craftServer != null) {
            for (Map.Entry<String, org.bukkit.command.Command> entry : ((CraftCommandMap) craftServer.getCommandMap()).getKnownCommands().entrySet()) {
                if (root.getChild(entry.getKey()) != null) {
                    continue;
                }
                if (!entry.getValue().testPermissionSilent(player.getBukkitEntity())) {
                    continue;
                }
                silkard$addBukkitCommand(root, entry.getKey(), entry.getValue(), craftServer);
            }
        }

        Collection<String> bukkit = new LinkedHashSet<>();
        for (CommandNode<SuggestionContext> node : root.getChildren()) {
            bukkit.add(node.getName());
        }

        PlayerCommandSendEvent event = new PlayerCommandSendEvent(player.getBukkitEntity(), new LinkedHashSet<>(bukkit));
        event.getPlayer().getServer().getPluginManager().callEvent(event);

        // Remove labels that were removed during the event; brigadier has no removeCommand, rebuild root instead
        RootCommandNode<SuggestionContext> filteredRoot = new RootCommandNode<>();
        for (CommandNode<SuggestionContext> node : new ArrayList<>(root.getChildren())) {
            if (event.getCommands().contains(node.getName())) {
                if (!org.spigotmc.SpigotConfig.sendNamespaced && node.getName().contains(":")) continue; // Spigot
                filteredRoot.addChild(node);
            }
        }
        // CraftBukkit end
        return new ClientboundCommandsPacket(filteredRoot, COMMAND_NODE_INSPECTOR);
    }

    @Unique
    private static void silkard$addBukkitCommand(RootCommandNode<SuggestionContext> root, String label, org.bukkit.command.Command command, CraftServer craftServer) {
        BukkitCommandWrapper wrapper = new BukkitCommandWrapper(craftServer, command);
        root.addChild(LiteralArgumentBuilder.<SuggestionContext>literal(label)
                .requires(PermissionProviderCheck.ALWAYS_PASS.cast())
                .executes(context -> 0)
                .then(RequiredArgumentBuilder.<SuggestionContext, String>argument("args", StringArgument.greedyString())
                        .suggests(wrapper.toBrigadier())
                        .executes(context -> 0))
                .build());
    }

    @Unique
    private static <S> void silkard$fillUsableCommands(CommandNode<S> source, CommandNode<S> target, S commandFilter, Map<CommandNode<S>, CommandNode<S>> converted) {
        for (CommandNode<S> child : source.getChildren()) {
            if (child.canUse(commandFilter)) {
                ArgumentBuilder<S, ?> builder = child.createBuilder();
                if (builder.getRedirect() != null) {
                    // CraftBukkit start - SPIGOT-8162: allow hidden subtrees
                    CommandNode<S> redirectTarget = converted.get(builder.getRedirect());
                    if (redirectTarget == null) {
                        redirectTarget = builder.getRedirect();
                        silkard$fillUsableCommands(redirectTarget, null, commandFilter, converted);
                    }
                    builder.redirect(redirectTarget);
                    // CraftBukkit end
                }

                CommandNode<S> node = builder.build();
                converted.put(child, node);
                if (target != null) target.addChild(node); // CraftBukkit
                if (!child.getChildren().isEmpty()) {
                    silkard$fillUsableCommands(child, node, commandFilter, converted);
                }
            }
        }
    }
}
