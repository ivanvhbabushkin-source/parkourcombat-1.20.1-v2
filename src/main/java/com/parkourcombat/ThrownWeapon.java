package com.parkourcombat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class ThrownWeapon extends AbstractArrow {
    private static final EntityDataAccessor<ItemStack> ITEM =
            SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(ThrownWeapon.class, EntityDataSerializers.BOOLEAN);
    private boolean dealt;

    public ThrownWeapon(EntityType<? extends ThrownWeapon> type, Level level) {
        super(type, level);
    }

    public ThrownWeapon(Level level, LivingEntity owner, ItemStack stack) {
        super(ParkourCombat.THROWN.get(), owner, level);
        entityData.set(ITEM, stack.copy());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ITEM, ItemStack.EMPTY);
        entityData.define(STUCK, false);
    }

    public ItemStack weapon() { return entityData.get(ITEM); }

    public boolean isStuck() { return entityData.get(STUCK); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) entityData.set(STUCK, inGround);
    }

    @Override
    protected ItemStack getPickupItem() { return weapon().copy(); }

    // брошенное оружие не исчезает со временем
    @Override
    protected void tickDespawn() {}

    @Override
    protected boolean canHitEntity(Entity e) { return !dealt && super.canHitEntity(e); }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        float damage = 1.0F;
        for (AttributeModifier m : weapon().getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            damage += (float) m.getAmount();
        }
        MobType mobType = target instanceof LivingEntity l ? l.getMobType() : MobType.UNDEFINED;
        damage = (damage + EnchantmentHelper.getDamageBonus(weapon(), mobType)) * 1.5F;
        dealt = true;
        if (target.hurt(damageSources().trident(this, owner == null ? this : owner), damage)
                && owner instanceof net.minecraft.server.level.ServerPlayer p) {
            ServerEvents.style(p, 40, "БРОСОК");
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.05, -0.1, -0.05));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        dealt = true;
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() { return SoundEvents.TRIDENT_HIT_GROUND; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Weapon", weapon().save(new CompoundTag()));
        tag.putBoolean("Dealt", dealt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ITEM, ItemStack.of(tag.getCompound("Weapon")));
        dealt = tag.getBoolean("Dealt");
    }
}
