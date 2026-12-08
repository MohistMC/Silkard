package org.bukkit.craftbukkit.command;

import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;
import org.bukkit.command.CommandSender;

public class DelegatePermissionSet implements PermissionSet {

    private final CommandNodeContext context;
    private final PermissionSet handle;

    public DelegatePermissionSet(CommandNodeContext context, PermissionSet handle) {
        this.context = context;
        this.handle = handle;
    }

    @Override
    public boolean hasPermission(Permission permission) {
        boolean hasPermission = handle.hasPermission(permission);

        CommandNode currentCommand = context.getCurrentCommand();
        if (currentCommand != null) {
            return hasPermission(hasPermission, org.bukkit.craftbukkit.command.VanillaCommandWrapper.getPermission(currentCommand));
        }

        if (permission.equals(Permissions.COMMANDS_ENTITY_SELECTORS)) {
            return hasPermission(hasPermission, "minecraft.command.selector");
        }

        return hasPermission;
    }

    public boolean hasPermission(boolean hasPermission, String bukkitPermission) {
        // World is null when loading functions
        return ((context.getLevel() == null || !context.getLevel().getCraftServer().ignoreVanillaPermissions) && hasPermission) || getBukkitSender().hasPermission(bukkitPermission);
    }

    public CommandSender getBukkitSender() {
        return context.getBukkitSender();
    }

    public static interface CommandNodeContext {

        CommandNode getCurrentCommand();

        void setCurrentCommand(CommandNode node);

        ServerLevel getLevel();

        CommandSender getBukkitSender();
    }
}
