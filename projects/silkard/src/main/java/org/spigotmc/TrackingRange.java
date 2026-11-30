package org.spigotmc;

import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Ghast;

public final class TrackingRange {

    private TrackingRange() {
    }

    public static int getEntityTrackingRange(Entity entity, int defaultRange) {
        if (defaultRange == 0) {
            return defaultRange;
        }
        SpigotWorldConfig config = ((ContextLevel) entity.level()).silkard$spigotConfig();
        ActivationRange.ActivationType type = ((ContextEntity) entity).silkard$activationType();
        if (entity instanceof ServerPlayer) {
            return config.playerTrackingRange;
        } else if (type == ActivationRange.ActivationType.MONSTER || type == ActivationRange.ActivationType.RAIDER) {
            return config.monsterTrackingRange;
        } else if (entity instanceof Ghast) {
            return Math.max(config.monsterTrackingRange, config.monsterActivationRange);
        } else if (type == ActivationRange.ActivationType.ANIMAL) {
            return config.animalTrackingRange;
        } else if (entity instanceof ItemFrame || entity instanceof Painting || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return config.miscTrackingRange;
        } else if (entity instanceof Display) {
            return config.displayTrackingRange;
        }
        return config.otherTrackingRange;
    }
}
