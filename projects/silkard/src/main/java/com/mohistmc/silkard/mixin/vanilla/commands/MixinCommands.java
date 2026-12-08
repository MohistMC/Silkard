package com.mohistmc.silkard.mixin.vanilla.commands;

import com.google.common.base.Joiner;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mohistmc.silkard.injected.commands.ContextCommands;
import com.mohistmc.silkard.injected.server.level.ContextServerLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.DevUtil;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import org.bukkit.Bukkit;
import org.bukkit.event.server.ServerCommandEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * @author Mgazul
 * @date 2026/6/8
 */
@Mixin(Commands.class)
public abstract class MixinCommands implements ContextCommands {

    @Shadow
    @Final
    private ParseBox parseBox;

    @Shadow
    @Final
    private static Logger LOGGER;

    // CraftBukkit start
    @Override
    public void dispatchServerCommand(CommandSourceStack sender, String command) {
        Joiner joiner = Joiner.on(" ");
        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        ServerCommandEvent event = new ServerCommandEvent(sender.getBukkitSender(), command);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        command = event.getCommand();

        String[] args = command.split(" ");

        String cmd = args[0];
        if (cmd.startsWith("minecraft:")) cmd = cmd.substring("minecraft:".length());
        if (cmd.startsWith("bukkit:")) cmd = cmd.substring("bukkit:".length());

        // Block disallowed commands
        if (cmd.equalsIgnoreCase("stop") || cmd.equalsIgnoreCase("kick") || cmd.equalsIgnoreCase("op")
                || cmd.equalsIgnoreCase("deop") || cmd.equalsIgnoreCase("ban") || cmd.equalsIgnoreCase("ban-ip")
                || cmd.equalsIgnoreCase("pardon") || cmd.equalsIgnoreCase("pardon-ip") || cmd.equalsIgnoreCase("reload")) {
            return;
        }

        // Handle vanilla commands;
        if (((ContextServerLevel) sender.getLevel()).getCraftServer().getCommandBlockOverride(args[0])) {
            args[0] = "minecraft:" + args[0];
        }

        String newCommand = joiner.join(args);
        this.performPrefixedCommand(sender, newCommand, newCommand);
    }
    // CraftBukkit end

    /**
     * @author Mgazul
     * @reason CraftBukkit - delegate to label overload
     */
    @Overwrite
    public void performPrefixedCommand(CommandSourceStack sender, String command) {
        // CraftBukkit start
        this.performPrefixedCommand(sender, command, command);
    }

    @Override
    public void performPrefixedCommand(CommandSourceStack sender, String command, String label) {
        command = Commands.trimOptionalPrefix(command);
        this.performCommand(sender, this.parseBox.parse(command, ParseContext.of(sender)), command, label);
        // CraftBukkit end
    }

    @Override
    public void performCommand(CommandSourceStack sender, ParseBox.Result command, String commandString, String label) {
        Profiler.get().push(() -> {
            return "/" + commandString;
        });
        // CraftBukkit start
        ContextChain<CommandSourceStack> contextchain = silkard$finishParsing(command, sender, label);
        // CraftBukkit end

        try {
            if (contextchain != null) {
                Commands.executeCommandInContext(sender, (executioncontext) -> {
                    ExecutionContext.queueInitialCommandExecution(executioncontext, commandString, contextchain, sender, CommandResultCallback.EMPTY);
                });
            }
        } catch (Exception exception) {
            MutableComponent mutablecomponent = Component.literal(exception.getMessage() == null ? exception.getClass().getName() : exception.getMessage());
            if (LOGGER.isDebugEnabled()) {
                LOGGER.error("Command exception: /{}", commandString, exception);
                StackTraceElement[] astacktraceelement = exception.getStackTrace();

                for (int i = 0; i < Math.min(astacktraceelement.length, 3); ++i) {
                    mutablecomponent.append("\n\n").append(astacktraceelement[i].getMethodName()).append("\n ").append(astacktraceelement[i].getFileName()).append(":").append(String.valueOf(astacktraceelement[i].getLineNumber()));
                }
            }

            sender.sendFailure(Component.translatable("command.failed").withStyle((chatmodifier) -> {
                return chatmodifier.withHoverEvent(new HoverEvent.ShowText(mutablecomponent));
            }));
            if (SharedConstants.DEBUG_VERBOSE_COMMAND_ERRORS || DevUtil.IS_RUNNING_IN_IDE) {
                sender.sendFailure(Component.literal(Util.describeError(exception)));
                LOGGER.error("'/{}' threw an exception", commandString, exception);
            }
        } finally {
            Profiler.get().pop();
        }
    }

    // CraftBukkit start
    @Unique
    private static @Nullable ContextChain<CommandSourceStack> silkard$finishParsing(ParseBox.Result command, CommandSourceStack sender, String label) {
        try {
            return command.unpack();
        } catch (CommandSyntaxException commandsyntaxexception) {
            sender.sendFailure(ComponentUtils.fromMessage(commandsyntaxexception.getRawMessage()));
            if (commandsyntaxexception.getInput() != null && commandsyntaxexception.getCursor() >= 0) {
                int i = Math.min(commandsyntaxexception.getInput().length(), commandsyntaxexception.getCursor());
                MutableComponent mutablecomponent = Component.empty().withStyle(ChatFormatting.GRAY).withStyle((style) -> {
                    return style.withClickEvent(new ClickEvent.SuggestCommand("/" + label)); // CraftBukkit - use label
                });

                if (i > 10) {
                    mutablecomponent.append(CommonComponents.ELLIPSIS);
                }

                mutablecomponent.append(commandsyntaxexception.getInput().substring(Math.max(0, i - 10), i));
                if (i < commandsyntaxexception.getInput().length()) {
                    Component component = Component.literal(commandsyntaxexception.getInput().substring(i)).withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE);

                    mutablecomponent.append(component);
                }

                mutablecomponent.append(Component.translatable("command.context.here").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
                sender.sendFailure(mutablecomponent);
            }

            return null;
        }
    }
    // CraftBukkit end

    @Mixin(CommandBox.class)
    public interface CommandBoxAccessor {

        @Accessor("dispatcher")
        CommandDispatcher<?> silkard$dispatcher();
    }
}
