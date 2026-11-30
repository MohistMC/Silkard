package org.spigotmc;

import com.mohistmc.silkard.injected.server.ContextMinecraftServer;
import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import com.mohistmc.silkard.injected.world.level.ContextLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class ActivationRange {

    private ActivationRange() {
    }

    public enum ActivationType {
        MONSTER,
        ANIMAL,
        RAIDER,
        MISC;

        AABB boundingBox = new AABB(0, 0, 0, 0, 0, 0);
    }

    private static AABB maxBB = new AABB(0, 0, 0, 0, 0, 0);

    public static ActivationType initializeEntityActivationType(Entity entity) {
        if (entity instanceof Raider) {
            return ActivationType.RAIDER;
        } else if (entity instanceof Monster || entity instanceof Slime) {
            return ActivationType.MONSTER;
        } else if (entity instanceof PathfinderMob || entity instanceof AmbientCreature) {
            return ActivationType.ANIMAL;
        }
        return ActivationType.MISC;
    }

    public static boolean initializeEntityActivationState(Entity entity, SpigotWorldConfig config) {
        if (config == null) {
            return false;
        }
        ActivationType type = ((ContextEntity) entity).silkard$activationType();
        return (type == ActivationType.MISC && config.miscActivationRange == 0)
                || (type == ActivationType.RAIDER && config.raiderActivationRange == 0)
                || (type == ActivationType.ANIMAL && config.animalActivationRange == 0)
                || (type == ActivationType.MONSTER && config.monsterActivationRange == 0)
                || entity instanceof Player
                || entity instanceof ThrowableProjectile
                || entity instanceof EnderDragon
                || entity instanceof EnderDragonPart
                || entity instanceof WitherBoss
                || entity instanceof AbstractHurtingProjectile
                || entity instanceof LightningBolt
                || entity instanceof PrimedTnt
                || entity instanceof EndCrystal
                || entity instanceof FireworkRocketEntity
                || entity instanceof ThrownTrident;
    }

    public static void activateEntities(Level level) {
        SpigotWorldConfig config = ((ContextLevel) level).silkard$spigotConfig();
        int miscRange = config.miscActivationRange;
        int raiderRange = config.raiderActivationRange;
        int animalRange = config.animalActivationRange;
        int monsterRange = config.monsterActivationRange;
        int maxRange = Math.max(Math.max(monsterRange, animalRange), Math.max(raiderRange, miscRange));
        maxRange = Math.min((config.simulationDistance << 4) - 8, maxRange);
        int currentTick = currentTick(level);

        for (Player player : level.players()) {
            ((ContextEntity) player).silkard$setActivatedTick(currentTick);
            if (config.ignoreSpectatorActivation && player.isSpectator()) {
                continue;
            }
            maxBB = player.getBoundingBox().inflate(maxRange, 256, maxRange);
            ActivationType.MISC.boundingBox = player.getBoundingBox().inflate(miscRange, 256, miscRange);
            ActivationType.RAIDER.boundingBox = player.getBoundingBox().inflate(raiderRange, 256, raiderRange);
            ActivationType.ANIMAL.boundingBox = player.getBoundingBox().inflate(animalRange, 256, animalRange);
            ActivationType.MONSTER.boundingBox = player.getBoundingBox().inflate(monsterRange, 256, monsterRange);
            level.getEntities().get(maxBB, ActivationRange::activateEntity);
        }
    }

    private static void activateEntity(Entity entity) {
        ContextEntity context = (ContextEntity) entity;
        int currentTick = currentTick(entity.level());
        if (currentTick > context.silkard$activatedTick()) {
            if (context.silkard$defaultActivationState()) {
                context.silkard$setActivatedTick(currentTick);
                return;
            }
            if (context.silkard$activationType().boundingBox.intersects(entity.getBoundingBox())) {
                context.silkard$setActivatedTick(currentTick);
            }
        }
    }

    public static boolean checkEntityImmunities(Entity entity) {
        if (entity.wasTouchingWater || entity.getRemainingFireTicks() > 0) {
            return true;
        }
        if (!(entity instanceof AbstractArrow arrow)) {
            if (!entity.onGround() || !entity.passengers.isEmpty() || entity.isPassenger()) {
                return true;
            }
        } else if (!arrow.isInGround()) {
            return true;
        }
        if (entity instanceof LivingEntity living) {
            if (living.hurtTime > 0 || !living.activeEffects.isEmpty()) {
                return true;
            }
            if (entity instanceof PathfinderMob mob && mob.getTarget() != null) {
                return true;
            }
            if (entity instanceof Villager villager && villager.canBreed()) {
                return true;
            }
            if (entity instanceof Animal animal) {
                if (animal.isBaby() || animal.isInLove()) {
                    return true;
                }
                if (entity instanceof Sheep sheep && sheep.isSheared()) {
                    return true;
                }
            }
            if (entity instanceof Creeper creeper && creeper.isIgnited()) {
                return true;
            }
        }
        return entity instanceof ExperienceOrb;
    }

    public static boolean checkIfActive(Entity entity) {
        if (entity instanceof FireworkRocketEntity || (entity instanceof ItemEntity && (entity.tickCount + entity.getId() + 1) % 4 == 0)) {
            return true;
        }
        ContextEntity context = (ContextEntity) entity;
        int currentTick = currentTick(entity.level());
        boolean active = context.silkard$activatedTick() >= currentTick || context.silkard$defaultActivationState();
        if (!active) {
            if ((currentTick - context.silkard$activatedTick() - 1) % 20 == 0) {
                if (checkEntityImmunities(entity)) {
                    context.silkard$setActivatedTick(currentTick + 20);
                }
                active = true;
            }
        } else if (!context.silkard$defaultActivationState() && entity.tickCount % 4 == 0 && !checkEntityImmunities(entity)) {
            active = false;
        }
        return active;
    }

    private static int currentTick(Level level) {
        MinecraftServer server = level.getServer();
        return server == null ? 0 : ((ContextMinecraftServer) server).silkard$currentTick();
    }
}
