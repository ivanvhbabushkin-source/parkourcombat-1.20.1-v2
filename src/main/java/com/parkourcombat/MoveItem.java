package com.parkourcombat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MoveItem extends Item {
    public enum Kind { GRAPPLE, ORB, SMOKE }

    private final Kind kind;

    public MoveItem(Kind kind) {
        super(new Item.Properties().stacksTo(kind == Kind.SMOKE ? 16 : 1));
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == Kind.GRAPPLE) {
            HitResult hit = player.pick(40.0, 0.0F, false);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.fail(stack);
            if (level.isClientSide) {
                Vec3 to = hit.getLocation().subtract(player.position());
                double speed = Math.min(2.6, 0.6 + to.length() * 0.09);
                player.setDeltaMovement(to.normalize().scale(speed).add(0, 0.25, 0));
            }
            player.getCooldowns().addCooldown(this, 25);
        } else if (kind == Kind.ORB) {
            if (level.isClientSide) {
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, 1.25, v.z);
            }
            player.getCooldowns().addCooldown(this, 80);
        } else {
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 150, 2, 1, 2, 0.01);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8))) {
                    mob.setTarget(null);
                    mob.setLastHurtByMob(null);
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100));
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.getCooldowns().addCooldown(this, 100);
        }
        if (!level.isClientSide) player.resetFallDistance();
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.2F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
