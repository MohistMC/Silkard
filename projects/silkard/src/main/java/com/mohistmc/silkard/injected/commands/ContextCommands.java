package com.mohistmc.silkard.injected.commands;

import com.mohistmc.silkard.util.ContextStateException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;

public interface ContextCommands {

    default void dispatchServerCommand(CommandSourceStack sender, String command) {
        throw new ContextStateException("Not implemented");
    }

    default void performPrefixedCommand(CommandSourceStack sender, String command, String label) {
        throw new ContextStateException("Not implemented");
    }

    default void performCommand(CommandSourceStack sender, ParseBox.Result command, String commandString, String label) {
        throw new ContextStateException("Not implemented");
    }
}
