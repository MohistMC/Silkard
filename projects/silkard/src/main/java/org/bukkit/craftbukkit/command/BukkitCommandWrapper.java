package org.bukkit.craftbukkit.command;

import com.mohistmc.silkard.injected.commands.ContextCommandSourceStack;
import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.logging.Level;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandException;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.CraftServer;

public class BukkitCommandWrapper implements com.mojang.brigadier.Command<CommandSourceStack>, Predicate<CommandSourceStack>, ServerOnlyCustomSuggestion {

    private final CraftServer server;
    private final Command command;
    public PermissionWrapper<? extends PermissionSetSupplier> boxPredicate;

    public BukkitCommandWrapper(CraftServer server, Command command) {
        this.server = server;
        this.command = command;
        this.boxPredicate = new PermissionWrapper<>();
    }

    public LiteralCommandNode<CommandSourceStack> register(CommandDispatcher<CommandSourceStack> dispatcher, String label) {
        return dispatcher.register(
                LiteralArgumentBuilder.<CommandSourceStack>literal(label).requires(this).executes(this)
                        .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("args", StringArgument.greedyString()).suggests(SuggestionProviders.serverOnly(this)).executes(this))
        );
    }

    @Override
    public boolean test(CommandSourceStack wrapper) {
        return test(wrapper.getBukkitSender());
    }

    public boolean test(CommandSender sender) {
        return sender != null && command.testPermissionSilent(sender);
    }

    public class PermissionWrapper<T extends PermissionSetSupplier> implements Predicate<T> {

        @Override
        public boolean test(PermissionSetSupplier supplier) {
            if (supplier instanceof ContextCommandSourceStack sourceStack) {
                return BukkitCommandWrapper.this.test(sourceStack.getBukkitSender());
            }
            if (supplier instanceof SuggestionContext context) {
                return BukkitCommandWrapper.this.test(getBukkitSender(context));
            }
            return false;
        }

        public <S extends PermissionSetSupplier> PermissionWrapper<S> cast() {
            return (PermissionWrapper<S>) this;
        }
    }

    @Override
    public int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSender sender = context.getSource().getBukkitSender();

        try {
            return server.dispatchCommand(sender, context.getInput()) ? 1 : 0;
        } catch (CommandException ex) {
            sender.sendMessage(org.bukkit.ChatColor.RED + "An internal error occurred while attempting to perform this command");
            server.getLogger().log(Level.SEVERE, null, ex);
            return 0;
        }
    }

    @Override
    public CompletableFuture<Suggestions> generate(MinecraftServer server, CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) throws CommandSyntaxException {
        List<String> results = this.server.tabComplete(getBukkitSender(context.getSource()), builder.getInput(), context.getSource().level().getMinecraftWorld(), context.getSource().position(), true);

        // Defaults to sub nodes, but we have just one giant args node, so offset accordingly
        builder = builder.createOffset(builder.getInput().lastIndexOf(' ') + 1);

        for (String s : results) {
            builder.suggest(s);
        }

        return builder.buildFuture();
    }

    private static CommandSender getBukkitSender(SuggestionContext context) {
        if (context instanceof GenericSuggestionContext generic) {
            return generic.getBukkitSender();
        }
        net.minecraft.world.entity.Entity entity = context.entity();
        return entity != null ? ((ContextEntity) entity).getBukkitEntity() : null;
    }
}
