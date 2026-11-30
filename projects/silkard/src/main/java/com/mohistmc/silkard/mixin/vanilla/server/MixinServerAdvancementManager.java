package com.mohistmc.silkard.mixin.vanilla.server;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerAdvancementManager;
import org.spigotmc.SpigotConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Mgazul
 * @date 2026/10/28
 */
@Mixin(ServerAdvancementManager.class)
public class MixinServerAdvancementManager {

    @Shadow @Mutable
    public Map<Identifier, AdvancementHolder> advancements;

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup$RegistryLookup;listElements()Ljava/util/stream/Stream;"))
    private Stream<Holder.Reference<Advancement>> silkard$filterDisabledAdvancements(HolderLookup.RegistryLookup<Advancement> registry) {
        return registry.listElements().filter(advancement -> {
            Identifier identifier = advancement.key().identifier();
            return SpigotConfig.disabledAdvancements == null || !(SpigotConfig.disabledAdvancements.contains("*")
                    || SpigotConfig.disabledAdvancements.contains(identifier.toString())
                    || SpigotConfig.disabledAdvancements.contains(identifier.getNamespace()));
        });
    }

    // CraftBukkit - SPIGOT-7734: mutable
    @Inject(method = "<init>", at = @At("RETURN"))
    private void silkard$mutableAdvancements(CallbackInfo ci) {
        this.advancements = new HashMap<>(this.advancements);
    }
}
