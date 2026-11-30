package com.mohistmc.silkard.mixin.vanilla.nbt;

import io.netty.buffer.ByteBufInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.spigotmc.LimitStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NbtIo.class)
public abstract class MixinNbtIo {

    // Spigot - account bytes read from network buffers
    @ModifyVariable(method = "read(Ljava/io/DataInput;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static DataInput silkard$limitNetworkNbt(DataInput value, DataInput input, NbtAccounter accounter) {
        if (input instanceof ByteBufInputStream byteBufInputStream) {
            return new DataInputStream(new LimitStream(byteBufInputStream, accounter));
        }
        return input;
    }
}
