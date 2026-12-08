package com.mohistmc.silkard.mixin.vanilla.server;

import net.minecraft.server.ServerFunctionLibrary;
import org.spongepowered.asm.mixin.Mixin;

// 26.4 parses functions via ParseBox; dispatcher redirect removed.
@Mixin(ServerFunctionLibrary.class)
public class MixinServerFunctionManager {
}
