package org.bukkit.craftbukkit;

import java.util.HashMap;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import org.bukkit.Sound;
import org.bukkit.SoundGroup;

public class CraftSoundGroup implements SoundGroup {

    private final BlockSoundSet handle;
    private static final HashMap<BlockSoundSet, CraftSoundGroup> SOUND_GROUPS = new HashMap<>();

    public static SoundGroup getSoundGroup(BlockSoundSet soundEffectType) {
        return SOUND_GROUPS.computeIfAbsent(soundEffectType, CraftSoundGroup::new);
    }

    private CraftSoundGroup(BlockSoundSet soundEffectType) {
        this.handle = soundEffectType;
    }

    private Sound convert(Optional<Holder<SoundEvent>> holder) {
        return holder.map(CraftSound::minecraftHolderToBukkit).orElse(null);
    }

    public BlockSoundSet getHandle() {
        return handle;
    }

    @Override
    public float getVolume() {
        return getHandle().volume();
    }

    @Override
    public float getPitch() {
        return getHandle().pitch();
    }

    @Override
    public Sound getBreakSound() {
        return convert(getHandle().breakSound());
    }

    @Override
    public Sound getStepSound() {
        return convert(getHandle().stepSound());
    }

    @Override
    public Sound getPlaceSound() {
        return convert(getHandle().placeSound());
    }

    @Override
    public Sound getHitSound() {
        return convert(getHandle().hitSound());
    }

    @Override
    public Sound getFallSound() {
        return convert(getHandle().fallSound());
    }
}
