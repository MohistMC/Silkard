package com.mohistmc.silkard.mixin.vanilla.world.entity;

import com.mohistmc.silkard.injected.world.entity.ContextEntity;
import com.mohistmc.silkard.injected.world.entity.ContextLivingEntity;
import com.mohistmc.silkard.injected.world.entity.player.ContextPlayer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.attribute.CraftAttributeMap;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Mgazul
 * @date 2026/4/2 17:00
 */
@Mixin(value = LivingEntity.class, priority = 199)
public abstract class MixinLivingEntity extends Entity implements ContextLivingEntity {

    // @formatter:off
    @Shadow @Final private AttributeMap attributes;
    @Shadow @Nullable public abstract AttributeInstance getAttribute(Holder<Attribute> holder);
    // @formatter:on


    // CraftBukkit start
    public int expToDrop;
    public ArrayList<ItemStack> drops = new ArrayList<org.bukkit.inventory.ItemStack>();
    public org.bukkit.craftbukkit.attribute.CraftAttributeMap craftAttributes;
    public boolean collides = true;
    public Set<UUID> collidableExemptions = new HashSet<>();
    public boolean bukkitPickUpLoot;
    public int invulnerableDuration = 20;

    public MixinLivingEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void silkard_initBukkit(EntityType<?> entityType, Level level, CallbackInfo ci) {
        this.collides = true;
        this.craftAttributes = new CraftAttributeMap(this.attributes);
        // CraftBukkit - setHealth(getMaxHealth()) inlined and simplified to skip the instanceof check for EntityPlayer, as getBukkitEntity() is not initialized in constructor
        this.entityData.set(LivingEntity.DATA_HEALTH_ID, (float) this.getAttribute(Attributes.MAX_HEALTH).getValue());
    }

    @Override
    public float getBukkitYaw() {
        return getYHeadRot();
    }
    // CraftBukkit end

    @Override
    public CraftAttributeMap silkard_craftAttributes() {
        return craftAttributes;
    }

    @Override
    public void silkard_craftAttributes(CraftAttributeMap craftAttributes) {
        this.craftAttributes = craftAttributes;
    }

    @Override
    public boolean silkard_collides() {
        return collides;
    }

    @Override
    public void silkard_collides(boolean collides) {
        this.collides = collides;
    }

    @Override
    public Set<UUID> silkard_collidableExemptions() {
        return collidableExemptions;
    }

    @Override
    public void silkard_collidableExemptions(Set<UUID> collidableExemptions) {
        this.collidableExemptions = collidableExemptions;
    }

    @Override
    public boolean silkard_bukkitPickUpLoot() {
        return bukkitPickUpLoot;
    }

    @Override
    public void silkard_bukkitPickUpLoot(boolean bukkitPickUpLoot) {
        this.bukkitPickUpLoot = bukkitPickUpLoot;
    }

    @Override
    public int invulnerableDuration() {
       return invulnerableDuration;
    }

    @Override
    public void invulnerableDuration(int duration) {
        invulnerableDuration = duration;
    }

    // CraftBukkit start - LivingEntity.patch
    @Unique
    private int silkard$expToDropField;

    @Unique
    private boolean silkard$forceDropsField;

    @Override
    public ArrayList<org.bukkit.inventory.ItemStack> silkard$drops() {
        return this.drops;
    }

    @Override
    public void silkard$setDrops(ArrayList<org.bukkit.inventory.ItemStack> drops) {
        this.drops = drops;
    }

    @Override
    public boolean silkard$forceDrops() {
        return this.silkard$forceDropsField;
    }

    @Override
    public void silkard$forceDrops(boolean forceDrops) {
        this.silkard$forceDropsField = forceDrops;
    }

    @Override
    public int silkard$expToDrop() {
        return this.silkard$expToDropField;
    }

    @Override
    public void silkard$expToDrop(int expToDrop) {
        this.silkard$expToDropField = expToDrop;
    }

    @Override
    public int getExpReward(net.minecraft.server.level.ServerLevel level, @Nullable Entity entity) {
        if (!this.wasExperienceConsumed() && (this.isAlwaysExperienceDropper() || this.lastHurtByPlayerMemoryTime > 0 && this.shouldDropExperience() && (Boolean) level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS))) {
            return ((LivingEntity) (Object) this).getExperienceReward(level, entity);
        }
        return 0;
    }

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void silkard$dropExperience(net.minecraft.server.level.ServerLevel level, @Nullable Entity killer, CallbackInfo ci) {
        // CraftBukkit - award the event-modified experience amount
        if (!(((Object) this) instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)) {
            net.minecraft.world.entity.ExperienceOrb.award(level, this.position(), this.silkard$expToDropField);
            this.silkard$expToDropField = 0;
        }
        ci.cancel();
    }

    @Override
    public void heal(float amount, org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason regainReason) {
        float current = this.getHealth();
        if (current > 0.0F) {
            org.bukkit.event.entity.EntityRegainHealthEvent event = new org.bukkit.event.entity.EntityRegainHealthEvent(this.getBukkitEntity(), amount, regainReason);
            if (((ContextEntity) (Object) this).silkard_valid()) {
                ((Entity) (Object) this).level().getCraftServer().getPluginManager().callEvent(event);
            }
            if (!event.isCancelled()) {
                this.setHealth((float) (this.getHealth() + event.getAmount()));
            }
        }
    }

    @Override
    public void setArrowCount(int count, boolean reset) {
        org.bukkit.event.entity.ArrowBodyCountChangeEvent event = org.bukkit.craftbukkit.event.CraftEventFactory.callArrowBodyCountChangeEvent((LivingEntity) (Object) this, this.getArrowCount(), count, reset);
        if (event.isCancelled()) {
            return;
        }
        ((LivingEntity) (Object) this).getEntityData().set(LivingEntity.DATA_ARROW_COUNT_ID, event.getNewAmount());
    }

    @Override
    public boolean removeAllEffects(org.bukkit.event.entity.EntityPotionEffectEvent.Cause cause) {
        return ((LivingEntity) (Object) this).removeAllEffects();
    }

    @Override
    public boolean addEffect(net.minecraft.world.effect.MobEffectInstance effect, org.bukkit.event.entity.EntityPotionEffectEvent.Cause cause) {
        return this.addEffect(effect, null, cause);
    }

    @Override
    public boolean addEffect(net.minecraft.world.effect.MobEffectInstance effect, @Nullable Entity source, org.bukkit.event.entity.EntityPotionEffectEvent.Cause cause) {
        org.bukkit.event.entity.EntityPotionEffectEvent event = org.bukkit.craftbukkit.event.CraftEventFactory.callEntityPotionEffectChangeEvent((LivingEntity) (Object) this, effect, null, cause);
        if (event.isCancelled()) {
            return false;
        }
        return ((LivingEntity) (Object) this).addEffect(effect, source);
    }

    @Override
    public boolean removeEffect(Holder<net.minecraft.world.effect.MobEffect> effect, org.bukkit.event.entity.EntityPotionEffectEvent.Cause cause) {
        org.bukkit.event.entity.EntityPotionEffectEvent event = org.bukkit.craftbukkit.event.CraftEventFactory.callEntityPotionEffectChangeEvent((LivingEntity) (Object) this, ((LivingEntity) (Object) this).getEffect(effect), null, cause);
        if (event.isCancelled()) {
            return false;
        }
        return ((LivingEntity) (Object) this).removeEffect(effect);
    }

    @Override
    public net.minecraft.world.effect.MobEffectInstance removeEffectNoUpdate(Holder<net.minecraft.world.effect.MobEffect> effect, org.bukkit.event.entity.EntityPotionEffectEvent.Cause cause) {
        org.bukkit.event.entity.EntityPotionEffectEvent event = org.bukkit.craftbukkit.event.CraftEventFactory.callEntityPotionEffectChangeEvent((LivingEntity) (Object) this, ((LivingEntity) (Object) this).getEffect(effect), null, cause);
        if (event.isCancelled()) {
            return null;
        }
        return ((LivingEntity) (Object) this).removeEffectNoUpdate(effect);
    }

    @Override
    public void onEquipItem(net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.world.item.ItemStack oldStack, net.minecraft.world.item.ItemStack stack, boolean silent) {
        ((LivingEntity) (Object) this).onEquipItem(slot, oldStack, stack);
    }

    @Override
    public void setItemSlot(net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.world.item.ItemStack itemStack, boolean silent) {
        this.onEquipItem(slot, this.equipment.set(slot, itemStack), itemStack, silent);
    }

    @Shadow @Final private net.minecraft.world.entity.EntityEquipment equipment;

    public void detectEquipmentUpdatesPublic() {
        this.detectEquipmentUpdates();
    }

    @Shadow
    private void detectEquipmentUpdates() { throw new AssertionError(); }

    @Shadow
    public abstract float getHealth();

    @Shadow
    public abstract void setHealth(float health);

    @Shadow
    public abstract int getArrowCount();

    @Shadow
    protected int lastHurtByPlayerMemoryTime;

    @Shadow
    public abstract boolean wasExperienceConsumed();

    @Shadow
    public abstract boolean isAlwaysExperienceDropper();

    @Shadow
    public abstract boolean shouldDropExperience();

    @Shadow
    protected abstract net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source);

    @Shadow
    protected abstract net.minecraft.sounds.SoundEvent getDeathSound();

    @Shadow
    private net.minecraft.sounds.SoundEvent getFallDamageSound(int fallHeight) { throw new AssertionError(); }

    @Override
    public net.minecraft.sounds.SoundEvent getHurtSound0(net.minecraft.world.damagesource.DamageSource source) {
        return this.getHurtSound(source);
    }

    @Override
    public net.minecraft.sounds.SoundEvent getDeathSound0() {
        return this.getDeathSound();
    }

    @Override
    public net.minecraft.sounds.SoundEvent getFallDamageSound0(int fallHeight) {
        return this.getFallDamageSound(fallHeight);
    }

    @Override
    public boolean canCollideWithBukkit(Entity entity) {
        return this.isPushable() && this.collides != this.collidableExemptions.contains(entity.getUUID());
    }

    /**
     * @author Mgazul
     * @reason CraftBukkit - respect the collides flag
     */
    @Overwrite
    public boolean isPickable() {
        return !this.isRemoved() && this.collides;
    }

    /**
     * @author Mgazul
     * @reason CraftBukkit - respect the collides flag
     */
    @Overwrite
    public boolean isPushable() {
        return ((LivingEntity) (Object) this).isAlive() && !((LivingEntity) (Object) this).isSpectator() && !((LivingEntity) (Object) this).onClimbable() && this.collides;
    }

    @Shadow
    protected int noActionTime;

    @Shadow
    protected boolean dead;

    @Shadow
    public float lastHurt;

    @Shadow
    public int damageCooldownTime;

    @Shadow
    public int hurtDuration;

    @Shadow
    public int hurtTime;

    @Shadow
    private DamageSource lastDamageSource;

    @Shadow
    private long lastDamageStamp;

    @Unique
    private EntityDamageEvent silkard$damageEvent;

    @Unique
    private boolean silkard$damageResult;

    @Shadow
    protected abstract void actuallyHurt(ServerLevel level, DamageSource source, float damage);

    @Shadow
    public abstract boolean isDeadOrDying();

    @Shadow
    public abstract boolean isInvulnerableTo(ServerLevel level, DamageSource source);

    @Shadow
    public abstract boolean isSleeping();

    @Shadow
    public abstract void stopSleeping();

    @Shadow
    public abstract net.minecraft.world.item.ItemStack getUseItem();

    @Shadow
    public abstract net.minecraft.world.item.ItemStack getItemBySlot(EquipmentSlot slot);

    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Shadow
    public abstract MobEffectInstance getEffect(Holder<MobEffect> effect);

    @Shadow
    public abstract int getArmorValue();

    @Shadow
    public abstract double getAttributeValue(Holder<Attribute> attribute);

    @Shadow
    public abstract float getAbsorptionAmount();

    @Shadow
    public abstract void setAbsorptionAmount(float amount);

    @Shadow
    public abstract CombatTracker getCombatTracker();

    @Shadow
    public abstract java.util.Collection<MobEffectInstance> getActiveEffects();

    @Shadow
    public abstract net.minecraft.world.item.ItemStack getItemBlockingWith();

    @Shadow
    public abstract net.minecraft.world.InteractionHand getUsedItemHand();

    @Shadow
    protected abstract void hurtArmor(DamageSource source, float damage);

    @Shadow
    protected abstract void hurtHelmet(DamageSource source, float damage);

    @Shadow
    protected abstract void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, boolean fullyBlocked);

    @Shadow
    protected abstract void resolveMobResponsibleForDamage(DamageSource source);

    @Shadow
    protected abstract Player resolvePlayerResponsibleForDamage(DamageSource source);

    @Shadow
    public abstract void dealDefaultKnockback(DamageSource source, float damage, boolean blocked);

    @Shadow
    protected abstract void playHurtSound(DamageSource source);

    @Shadow
    public abstract void makeSound(net.minecraft.sounds.SoundEvent sound);

    @Shadow
    public abstract void die(DamageSource source);

    @Shadow
    private void playSecondaryHurtSound(DamageSource source) { throw new AssertionError(); }

    @Shadow
    private boolean checkTotemDeathProtection(DamageSource source) { throw new AssertionError(); }

    @Shadow
    protected abstract boolean shouldDropLoot(ServerLevel level);

    @Shadow
    protected abstract void dropEquipment(ServerLevel level);

    @Shadow
    protected abstract void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKilled);

    @Shadow
    protected abstract void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean playerKilled);

    @Shadow
    protected abstract void dropExperience(ServerLevel level, @Nullable Entity killer);

    /**
     * @author Mgazul
     * @reason CraftBukkit - fire EntityDeathEvent before dropping experience
     */
    @Overwrite
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        boolean playerKilled = this.lastHurtByPlayerMemoryTime > 0;
        this.dropEquipment(level);
        if (this.shouldDropLoot(level)) {
            this.dropFromLootTable(level, source, playerKilled);
            this.dropCustomDeathLoot(level, source, playerKilled);
        }
        org.bukkit.craftbukkit.event.CraftEventFactory.callEntityDeathEvent((LivingEntity) (Object) this, source, this.drops);
        this.drops = new ArrayList<>();
        this.dropExperience(level, source.getEntity());
    }

    /**
     * @author Mgazul
     * @reason CraftBukkit - fire and apply EntityDamageEvent
     */
    @Overwrite
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableTo(level, source)) {
            return false;
        } else if (this.isDeadOrDying() || this.isRemoved() || this.dead || this.getHealth() <= 0.0F) {
            return false;
        } else if (source.is(DamageTypeTags.IS_FIRE) && this.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            return false;
        }

        if (this.isSleeping()) {
            this.stopSleeping();
        }

        this.noActionTime = 0;
        if (damage < 0.0F) {
            damage = 0.0F;
        }

        float originalDamage = damage;
        net.minecraft.world.item.ItemStack itemInUse = this.getUseItem();
        EntityDamageEvent event = this.silkard$handleEntityDamage(source, damage);
        damage = (float) (event.getDamage(DamageModifier.BASE) + event.getDamage(DamageModifier.FREEZING) + event.getDamage(DamageModifier.HARD_HAT));
        float damageBlocked = (float) -event.getDamage(DamageModifier.BLOCKING);
        damage -= damageBlocked;
        boolean blocked = damageBlocked > 0.0F;

        if (Float.isNaN(damage) || Float.isInfinite(damage)) {
            damage = Float.MAX_VALUE;
        }

        boolean tookFullDamage = true;
        if (this.damageCooldownTime > (float) this.invulnerableDuration / 2.0F && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            if (damage <= this.lastHurt) {
                return false;
            }
            if (!this.silkard$dispatchDamageEvent(level, source, (float) event.getFinalDamage() - this.lastHurt, event)) {
                return false;
            }
            this.lastHurt = damage;
            tookFullDamage = false;
        } else {
            if (!this.silkard$dispatchDamageEvent(level, source, (float) event.getFinalDamage(), event)) {
                return false;
            }
            this.lastHurt = damage;
            this.damageCooldownTime = this.invulnerableDuration;
            this.hurtDuration = 10;
            this.hurtTime = this.hurtDuration;
        }

        this.resolveMobResponsibleForDamage(source);
        this.resolvePlayerResponsibleForDamage(source);
        if (tookFullDamage) {
            BlocksAttacks blocksAttacks = itemInUse.get(DataComponents.BLOCKS_ATTACKS);
            if (blocked && blocksAttacks != null) {
                blocksAttacks.onBlocked(level, (LivingEntity) (Object) this);
            } else {
                level.broadcastDamageEvent((LivingEntity) (Object) this, source);
            }

            if (!source.is(DamageTypeTags.NO_IMPACT) && !blocked) {
                this.markHurt();
            }
            if (!source.is(DamageTypeTags.NO_KNOCKBACK)) {
                this.dealDefaultKnockback(source, damage, blocked);
            }
        }

        if (this.isDeadOrDying()) {
            if (!this.checkTotemDeathProtection(source)) {
                if (tookFullDamage) {
                    this.makeSound(this.getDeathSound());
                    this.playSecondaryHurtSound(source);
                }
                this.die(source);
            }
        } else if (tookFullDamage) {
            this.playHurtSound(source);
            this.playSecondaryHurtSound(source);
        }

        boolean success = !blocked;
        if (success) {
            this.lastDamageSource = source;
            this.lastDamageStamp = this.level().getGameTime();
            for (MobEffectInstance effect : new LinkedList<>(this.getActiveEffects())) {
                effect.onMobHurt(level, (LivingEntity) (Object) this, source, damage);
            }
        }

        if ((Object) this instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.ENTITY_HURT_PLAYER.trigger(serverPlayer, source, originalDamage, damage, blocked);
            if (damageBlocked > 0.0F && damageBlocked < Float.MAX_VALUE) {
                serverPlayer.awardStat(Stats.DAMAGE_BLOCKED_BY_SHIELD, Math.round(damageBlocked * 10.0F));
            }
        }
        if (source.getEntity() instanceof ServerPlayer sourcePlayer) {
            CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(sourcePlayer, (LivingEntity) (Object) this, source, originalDamage, damage, blocked);
        }
        return success;
    }

    @Unique
    private EntityDamageEvent silkard$handleEntityDamage(DamageSource source, float damage) {
        float originalDamage = damage;

        com.google.common.base.Function<Double, Double> freezing = value -> {
            if (source.is(DamageTypeTags.IS_FREEZING) && this.is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)) {
                return -(value - value * 5.0F);
            }
            return -0.0;
        };
        float freezingModifier = freezing.apply((double) damage).floatValue();
        damage += freezingModifier;

        com.google.common.base.Function<Double, Double> hardHat = value -> {
            if (source.is(DamageTypeTags.DAMAGES_HELMET) && !this.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                return -(value - value * 0.75F);
            }
            return -0.0;
        };
        float hardHatModifier = hardHat.apply((double) damage).floatValue();
        damage += hardHatModifier;

        com.google.common.base.Function<Double, Double> blocking = value -> -(double) this.silkard$calculateItemBlocking(source, value.floatValue());
        float blockingModifier = blocking.apply((double) damage).floatValue();
        damage += blockingModifier;

        com.google.common.base.Function<Double, Double> armor = value -> -(value - this.silkard$getDamageAfterArmorAbsorb(source, value.floatValue()));
        float armorModifier = armor.apply((double) damage).floatValue();
        damage += armorModifier;

        com.google.common.base.Function<Double, Double> resistance = value -> {
            if (!source.is(DamageTypeTags.BYPASSES_EFFECTS) && this.hasEffect(MobEffects.RESISTANCE) && !source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
                int absorbValue = (this.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1) * 5;
                float reduced = value.floatValue() * (25 - absorbValue) / 25.0F;
                return -(value - Math.max(reduced, 0.0F));
            }
            return -0.0;
        };
        float resistanceModifier = resistance.apply((double) damage).floatValue();
        damage += resistanceModifier;

        com.google.common.base.Function<Double, Double> magic = value -> -(value - this.silkard$getDamageAfterMagicAbsorb(source, value.floatValue()));
        float magicModifier = magic.apply((double) damage).floatValue();
        damage += magicModifier;

        com.google.common.base.Function<Double, Double> absorption = value -> -(Math.max(value - Math.max(value - this.getAbsorptionAmount(), 0.0F), 0.0F));
        float absorptionModifier = absorption.apply((double) damage).floatValue();

        return org.bukkit.craftbukkit.event.CraftEventFactory.handleLivingEntityDamageEvent((LivingEntity) (Object) this, source, originalDamage,
            freezingModifier, hardHatModifier, blockingModifier, armorModifier, resistanceModifier, magicModifier, absorptionModifier,
            freezing, hardHat, blocking, armor, resistance, magic, absorption);
    }

    @Unique
    private float silkard$getDamageAfterArmorAbsorb(DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return CombatRules.getDamageAfterAbsorb((LivingEntity) (Object) this, damage, source, this.getArmorValue(), (float) this.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        }
        return damage;
    }

    @Unique
    private float silkard$getDamageAfterMagicAbsorb(DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            return damage;
        }
        if (damage <= 0.0F) {
            return 0.0F;
        }
        if (source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            return damage;
        }

        float protection = 0.0F;
        if (this.level() instanceof ServerLevel serverLevel) {
            protection = EnchantmentHelper.getDamageProtection(serverLevel, (LivingEntity) (Object) this, source);
        }
        if (protection > 0.0F) {
            damage = CombatRules.getDamageAfterMagicAbsorb(damage, protection);
        }
        return damage;
    }

    @Unique
    private float silkard$calculateItemBlocking(DamageSource source, float damage) {
        if (damage <= 0.0F) {
            return 0.0F;
        }

        net.minecraft.world.item.ItemStack blockingWith = this.getItemBlockingWith();
        if (blockingWith == null) {
            return 0.0F;
        }

        BlocksAttacks blocksAttacks = blockingWith.get(DataComponents.BLOCKS_ATTACKS);
        if (blocksAttacks == null || blocksAttacks.bypassedBy().map(types -> types.contains(source.typeHolder())).orElse(false)) {
            return 0.0F;
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return 0.0F;
        }

        Vec3 sourcePosition = source.getSourcePosition();
        double angle;
        if (sourcePosition != null) {
            Vec3 viewVector = this.calculateViewVector(0.0F, this.getYHeadRot());
            Vec3 vectorTo = sourcePosition.subtract(this.position());
            vectorTo = new Vec3(vectorTo.x, 0.0, vectorTo.z).normalize();
            angle = Math.acos(vectorTo.dot(viewVector));
        } else {
            angle = Math.PI;
        }
        return blocksAttacks.resolveBlockedDamage(source, damage, angle).orElse(0.0F);
    }

    @Unique
    private void silkard$applyItemBlocking(ServerLevel level, DamageSource source, float damage, float blockedDamage) {
        net.minecraft.world.item.ItemStack blockingWith = this.getItemBlockingWith();
        if (blockingWith == null) {
            return;
        }

        BlocksAttacks blocksAttacks = blockingWith.get(DataComponents.BLOCKS_ATTACKS);
        if (blocksAttacks == null || blocksAttacks.bypassedBy().map(types -> types.contains(source.typeHolder())).orElse(false)) {
            return;
        }

        blocksAttacks.hurtBlockingItem(this.level(), blockingWith, (LivingEntity) (Object) this, this.getUsedItemHand(), blockedDamage);
        if (blockedDamage > 0.0F && !source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() instanceof LivingEntity attacker) {
            this.blockUsingItem(level, attacker, source, damage, blockedDamage >= damage);
        }
    }

    @Override
    @Nullable
    public EntityDamageEvent silkard$damageEvent() {
        return this.silkard$damageEvent;
    }

    @Override
    public void silkard$applyDamageEvent(ServerLevel level, DamageSource source, float damage, EntityDamageEvent event) {
        this.silkard$damageResult = this.silkard$actuallyHurt(level, source, damage, event);
    }

    @Unique
    private boolean silkard$dispatchDamageEvent(ServerLevel level, DamageSource source, float damage, EntityDamageEvent event) {
        if (event.isCancelled()) {
            return false;
        }
        EntityDamageEvent previousEvent = this.silkard$damageEvent;
        boolean previousResult = this.silkard$damageResult;
        this.silkard$damageEvent = event;
        this.silkard$damageResult = false;
        try {
            this.actuallyHurt(level, source, damage);
            return this.silkard$damageResult;
        } finally {
            this.silkard$damageEvent = previousEvent;
            this.silkard$damageResult = previousResult;
        }
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void silkard$applyLivingDamageEvent(ServerLevel level, DamageSource source, float damage, CallbackInfo ci) {
        if (this.silkard$damageEvent != null) {
            this.silkard$applyDamageEvent(level, source, damage, this.silkard$damageEvent);
            ci.cancel();
        }
    }

    @Unique
    private boolean silkard$actuallyHurt(ServerLevel level, DamageSource source, float damage, EntityDamageEvent event) {
        if (this.isInvulnerableTo(level, source) || event.isCancelled()) {
            return false;
        }

        if (source.getEntity() instanceof Player player) {
            player.resetAttackStrengthTicker();
        }

        if (event.getDamage(DamageModifier.RESISTANCE) < 0) {
            float resisted = (float) -event.getDamage(DamageModifier.RESISTANCE);
            if (resisted > 0.0F && resisted < Float.MAX_VALUE) {
                if ((Object) this instanceof ServerPlayer serverPlayer) {
                    serverPlayer.awardStat(Stats.DAMAGE_RESISTED, Math.round(resisted * 10.0F));
                } else if (source.getEntity() instanceof ServerPlayer sourcePlayer) {
                    sourcePlayer.awardStat(Stats.DAMAGE_DEALT_RESISTED, Math.round(resisted * 10.0F));
                }
            }
        }

        if (source.is(DamageTypeTags.DAMAGES_HELMET) && !this.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            this.hurtHelmet(source, damage);
        }
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            float armorDamage = (float) (event.getDamage() + event.getDamage(DamageModifier.BLOCKING) + event.getDamage(DamageModifier.HARD_HAT));
            this.hurtArmor(source, armorDamage);
        }
        if (event.getDamage(DamageModifier.BLOCKING) < 0) {
            this.silkard$applyItemBlocking(level, source, damage, (float) -event.getDamage(DamageModifier.BLOCKING));
        }

        boolean human = (Object) this instanceof Player;
        float originalDamage = (float) event.getDamage();
        float absorbed = (float) -event.getDamage(DamageModifier.ABSORPTION);
        this.setAbsorptionAmount(Math.max(this.getAbsorptionAmount() - absorbed, 0.0F));

        if (absorbed > 0.0F && absorbed < Float.MAX_VALUE) {
            if ((Object) this instanceof Player player) {
                player.awardStat(Stats.DAMAGE_ABSORBED, Math.round(absorbed * 10.0F));
            }
            if (source.getEntity() instanceof ServerPlayer sourcePlayer) {
                sourcePlayer.awardStat(Stats.DAMAGE_DEALT_ABSORBED, Math.round(absorbed * 10.0F));
            }
        }

        if (damage > 0.0F || !human) {
            if ((Object) this instanceof Player player) {
                ((ContextPlayer) player).causeFoodExhaustion(source.getFoodExhaustion(), org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason.DAMAGED);
                if (damage < Float.MAX_VALUE) {
                    player.awardStat(Stats.DAMAGE_TAKEN, Math.round(damage * 10.0F));
                }
            }
            this.getCombatTracker().recordDamage(source, damage);
            this.setHealth(this.getHealth() - damage);
            if (!human) {
                this.setAbsorptionAmount(this.getAbsorptionAmount() - damage);
            }
            this.gameEvent(GameEvent.ENTITY_DAMAGE);
            return true;
        }

        if (event.getDamage(DamageModifier.BLOCKING) < 0) {
            if ((Object) this instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.ENTITY_HURT_PLAYER.trigger(serverPlayer, source, damage, originalDamage, true);
                float blocked = (float) -event.getDamage(DamageModifier.BLOCKING);
                if (blocked > 0.0F && blocked < Float.MAX_VALUE) {
                    serverPlayer.awardStat(Stats.DAMAGE_BLOCKED_BY_SHIELD, Math.round(originalDamage * 10.0F));
                }
            }
            if (source.getEntity() instanceof ServerPlayer sourcePlayer) {
                CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(sourcePlayer, (LivingEntity) (Object) this, source, damage, originalDamage, true);
            }
            return true;
        }
        return originalDamage > 0.0F;
    }

    @Inject(method = "stopFallFlying", at = @At("HEAD"), cancellable = true)
    private void silkard$toggleGlideOff(CallbackInfo ci) {
        if (org.bukkit.craftbukkit.event.CraftEventFactory.callToggleGlideEvent((LivingEntity) (Object) this, false).isCancelled()) {
            ci.cancel();
        }
    }
    // CraftBukkit end
}
