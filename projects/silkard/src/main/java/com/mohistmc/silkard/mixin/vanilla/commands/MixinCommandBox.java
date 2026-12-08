package com.mohistmc.silkard.mixin.vanilla.commands;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBox;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.bukkit.craftbukkit.command.BukkitCommandWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Mgazul
 * @date 2026/12/9
 */
@Mixin(CommandBox.class)
public abstract class MixinCommandBox {

    // CraftBukkit - bukkit command nodes use their own permission wrapper
    @Inject(method = "canNodeRun", at = @At("HEAD"), cancellable = true)
    private static void silkard$canNodeRun(CommandNode<? extends PermissionSetSupplier> node, PermissionSetSupplier context, CallbackInfoReturnable<Boolean> cir) {
        if (node instanceof RootCommandNode) {
            return;
        }
        Predicate<? extends PermissionSetSupplier> requirement = node.getRequirement();
        if (requirement instanceof BukkitCommandWrapper.PermissionWrapper<?> wrapper) {
            cir.setReturnValue(wrapper.test(context));
        }
    }

    // CraftBukkit - convert bukkit command nodes without vanilla permission checks
    @Inject(method = "convertNodePermissionCheck", at = @At("HEAD"), cancellable = true)
    private static void silkard$convertNodePermissionCheck(Predicate<? extends PermissionSetSupplier> original, CallbackInfoReturnable<Predicate> cir) {
        if (original instanceof BukkitCommandWrapper wrapper) {
            cir.setReturnValue(wrapper.boxPredicate.cast());
        }
    }
}
