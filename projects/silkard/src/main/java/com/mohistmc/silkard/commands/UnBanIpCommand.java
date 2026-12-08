package com.mohistmc.silkard.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.bukkit.BanList;
import org.bukkit.Bukkit;

/**
 * Restores {@code /unban-ip} against the Bukkit IP ban list.
 */
public class UnBanIpCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("unban-ip")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
                .then(
                    Commands.argument("target", StringArgument.word())
                        .suggests(
                            net.minecraft.commands.suggestions.SuggestionProviders.serverOnly(
                                (server, context, builder) -> SuggestionContext.suggest(
                                    server.getPlayerList().getIpBans().getUserList(), builder
                                )
                            )
                        )
                        .executes(context -> unbanIp(StringArgument.getString(context, "target")))
                )
        );
    }

    private static int unbanIp(String address) {
        BanList banList = Bukkit.getBanList(BanList.Type.IP);
        banList.pardon(address);
        return 1;
    }
}
