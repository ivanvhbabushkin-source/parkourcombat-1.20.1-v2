package com.parkourcombat;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ParkourCombat.ID)
public class ServerEvents {

    private static long now(Entity e) { return e.level().getGameTime(); }

    private static boolean ready(ServerPlayer p, String key, int cooldown) {
        CompoundTag d = p.getPersistentData();
        if (now(p) < d.getLong(key)) return false;
        d.putLong(key, now(p) + cooldown);
        return true;
    }

    private static void sound(Entity e, SoundEvent s, float pitch) {
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.PLAYERS, 1.0F, pitch);
    }

    public static void style(ServerPlayer p, int points, String text) {
        CompoundTag d = p.getPersistentData();
        int total = now(p) - d.getLong("pk_style_time") > 100 ? 0 : d.getInt("pk_style");
        total += points;
        d.putInt("pk_style", total);
        d.putLong("pk_style_time", now(p));
        String rank = total >= 600 ? "SSS" : total >= 400 ? "S" : total >= 260 ? "A"
                : total >= 160 ? "B" : total >= 80 ? "C" : "D";
        p.displayClientMessage(Component.literal("[" + rank + "] +" + text + "  " + total)
                .withStyle(ChatFormatting.GOLD), true);
    }

    public static void handle(ServerPlayer p, int action) {
        CompoundTag d = p.getPersistentData();
        ItemStack held = p.getMainHandItem();
        switch (action) {
            case Net.PARRY -> {
                if (!ready(p, "pk_parry_cd", 16)) return;
                d.putLong("pk_parry", now(p) + 8);
                Net.anim(p, action);
                p.swing(InteractionHand.MAIN_HAND, true);
            }
            case Net.DASH -> {
                if (!ready(p, "pk_dash_cd", 18)) return;
                d.putLong("pk_dash", now(p) + 8);
                p.causeFoodExhaustion(0.3F);
                Net.anim(p, action);
                sound(p, SoundEvents.PHANTOM_FLAP, 1.6F);
            }
            case Net.THROW -> {
                if (!ParkourCombat.isWeapon(held) || !ready(p, "pk_throw_cd", 8)) return;
                ThrownWeapon w = new ThrownWeapon(p.level(), p, held);
                w.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0F, 2.8F, 0.2F);
                if (p.getAbilities().instabuild) w.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                else {
                    w.pickup = AbstractArrow.Pickup.ALLOWED;
                    p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                p.level().addFreshEntity(w);
                p.swing(InteractionHand.MAIN_HAND, true);
                sound(p, SoundEvents.TRIDENT_THROW, 1.0F);
                Net.anim(p, action);
            }
            case Net.CLING -> {
                if (!ParkourCombat.isWeapon(held)) return;
                if (p.level().noCollision(p, p.getBoundingBox().inflate(0.7, 0.0, 0.7))) return;
                p.resetFallDistance();
                Net.anim(p, action);
                if (ready(p, "pk_cling_wear", 20)) {
                    held.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                    sound(p, SoundEvents.GRINDSTONE_USE, 1.4F);
                }
            }
            case Net.SLAM -> {
                if (p.onGround()) return;
                d.putLong("pk_slam", now(p) + 60);
                Net.anim(p, action);
            }
            case Net.WALLJUMP -> {
                p.resetFallDistance();
                sound(p, SoundEvents.ARMOR_EQUIP_CHAIN, 1.3F);
                Net.anim(p, action);
            }
            case Net.KICK -> {
                if (!ready(p, "pk_kick_cd", 14)) return;
                boolean up = p.isShiftKeyDown();
                Net.anim(p, up ? Net.UPPERCUT : Net.KICK);
                Vec3 look = p.getLookAngle();
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().expandTowards(look.scale(2.5)).inflate(0.5), x -> x != p && x.isAlive())) {
                    if (!p.hasLineOfSight(t) || !t.hurt(p.damageSources().playerAttack(p), up ? 4.0F : 6.0F)) continue;
                    if (up) t.push(0, 0.9, 0);
                    else t.knockback(1.6, -look.x, -look.z);
                    t.hurtMarked = true;
                    style(p, 30, up ? "АППЕРКОТ" : "УДАР НОГОЙ");
                }
                sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F);
            }
            case Net.SPIN -> {
                if (!ParkourCombat.isWeapon(held) || !ready(p, "pk_spin_cd", 60)) return;
                Net.anim(p, action);
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().inflate(3, 0.5, 3), x -> x != p && x.isAlive())) {
                    if (!p.hasLineOfSight(t) || !t.hurt(p.damageSources().playerAttack(p), 8.0F)) continue;
                    t.knockback(1.0, p.getX() - t.getX(), p.getZ() - t.getZ());
                    t.hurtMarked = true;
                    style(p, 40, "ВИХРЬ");
                }
                held.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F);
            }
            case Net.SLIDE -> {
                if (!ready(p, "pk_slide_cd", 20)) return;
                Net.anim(p, action);
                for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().expandTowards(p.getLookAngle().scale(3)).inflate(0.3), x -> x != p && x.isAlive())) {
                    if (t.hurt(p.damageSources().playerAttack(p), 3.0F)) t.push(0, 0.45, 0);
                    t.hurtMarked = true;
                }
            }
            case Net.DOUBLEJUMP, Net.WALLRUN, Net.BACKFLIP -> {
                if (action != Net.BACKFLIP) p.resetFallDistance();
                Net.anim(p, action);
            }
            default -> {}
        }
    }

    private static boolean inFront(ServerPlayer p, Vec3 from) {
        Vec3 to = from.subtract(p.getEyePosition()).normalize();
        return p.getLookAngle().dot(to) > 0.2;
    }

    private static void parried(ServerPlayer p) {
        sound(p, SoundEvents.ANVIL_LAND, 1.8F);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.FLASH, p.getX(), p.getEyeY(), p.getZ(), 1, 0, 0, 0, 0);
        p.heal(2.0F);
        style(p, 60, "ПАРИРОВАНИЕ");
    }

    // отражение стрел и фаерболов
    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent e) {
        if (!(e.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof ServerPlayer p)) return;
        Projectile proj = e.getProjectile();
        if (now(p) >= p.getPersistentData().getLong("pk_parry") || !inFront(p, proj.position())) return;
        e.setCanceled(true);
        Vec3 v = p.getLookAngle().scale(Math.max(2.0, proj.getDeltaMovement().length() * 2.0));
        proj.setOwner(p);
        proj.setDeltaMovement(v);
        if (proj instanceof AbstractHurtingProjectile h) {
            h.xPower = v.x * 0.05;
            h.yPower = v.y * 0.05;
            h.zPower = v.z * 0.05;
        }
        proj.hurtMarked = true;
        parried(p);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = p.getPersistentData();
        if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity direct = e.getSource().getDirectEntity();
        // неуязвимость во время рывка
        if (direct != null && now(p) < d.getLong("pk_dash")) {
            e.setCanceled(true);
            return;
        }
        if (direct instanceof LivingEntity attacker && now(p) < d.getLong("pk_parry") && inFront(p, attacker.getEyePosition())) {
            e.setCanceled(true);
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2));
            attacker.knockback(1.0, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
            parried(p);
        }
    }

    // скрытое убийство: сзади в приседе или сверху по ничего не подозревающему мобу
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof ServerPlayer p)) return;
        if (!(e.getEntity() instanceof Mob mob) || !ParkourCombat.isWeapon(p.getMainHandItem())) return;
        if (mob.getTarget() == p) return;
        Vec3 toPlayer = p.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        Vec3 look = Vec3.directionFromRotation(0, mob.yHeadRot);
        boolean behind = p.isShiftKeyDown() && look.dot(toPlayer) < -0.3;
        boolean fromAbove = p.fallDistance > 2.0F && p.getY() > mob.getY() + 1.0;
        if (!behind && !fromAbove) return;
        boolean boss = mob.getMaxHealth() > 100.0F;
        e.setAmount(boss ? e.getAmount() * 3.0F : Math.max(e.getAmount(), mob.getMaxHealth() * 10.0F));
        if (fromAbove) p.resetFallDistance();
        sound(mob, SoundEvents.PLAYER_ATTACK_CRIT, 0.6F);
        style(p, 100, "СКРЫТОЕ УБИЙСТВО");
    }

    // присевшего игрока моб не замечает, если смотрит в другую сторону
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (!(e.getNewTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof Mob mob)) return;
        if (!p.isShiftKeyDown() || mob.getLastHurtByMob() == p || mob.distanceToSqr(p) < 4.0) return;
        Vec3 to = p.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (Vec3.directionFromRotation(0, mob.yHeadRot).dot(to) < 0.3) e.setCanceled(true);
    }

    // лечение кровью вблизи, как в Ultrakill
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) {
            if (p.distanceToSqr(e.getEntity()) < 25.0) p.heal(3.0F);
            style(p, 50, "УБИЙСТВО");
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || now(p) >= p.getPersistentData().getLong("pk_slam")) return;
        p.getPersistentData().putLong("pk_slam", 0);
        float damage = Math.min(20.0F, 4.0F + e.getDistance());
        e.setCanceled(true);
        for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4, 1, 4), x -> x != p && x.isAlive())) {
            if (t.hurt(p.damageSources().explosion(p, p), damage)) t.push(0, 0.8, 0);
            t.hurtMarked = true;
        }
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY(), p.getZ(), 8, 2, 0.1, 2, 0);
        sound(p, SoundEvents.GENERIC_EXPLODE, 1.2F);
    }
}
