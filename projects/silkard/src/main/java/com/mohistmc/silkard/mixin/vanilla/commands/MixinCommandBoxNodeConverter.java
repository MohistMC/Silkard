package com.mohistmc.silkard.mixin.vanilla.commands;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Mgazul
 * @date 2026/12/9
 */
@Mixin(targets = "net.minecraft.commands.CommandBox$NodeConverter")
public abstract class MixinCommandBoxNodeConverter {

    @Unique
    private CommandNode<?> silkard$rootInput;

    @Inject(method = "convert(Lcom/mojang/brigadier/tree/RootCommandNode;)Lcom/mojang/brigadier/tree/RootCommandNode;", at = @At("HEAD"))
    private void silkard$captureRoot(RootCommandNode<?> input, CallbackInfoReturnable<RootCommandNode<?>> cir) {
        this.silkard$rootInput = input;
    }

    // CraftBukkit - root redirects must resolve against the converted root
    @Redirect(method = "resolvePostponedNodes", at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/tree/CommandNode;getRedirect()Lcom/mojang/brigadier/tree/CommandNode;"))
    private CommandNode<?> silkard$redirectToRoot(CommandNode<?> node) {
        CommandNode<?> redirect = node.getRedirect();
        if (redirect instanceof RootCommandNode) {
            return this.silkard$rootInput;
        }
        return redirect;
    }
}
