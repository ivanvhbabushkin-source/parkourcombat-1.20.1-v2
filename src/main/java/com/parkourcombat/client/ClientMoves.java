package com.parkourcombat.client;

import com.parkourcombat.Net;
import com.parkourcombat.ParkourCombat;
import com.parkourcombat.ThrownWeapon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// движение игрока считается на клиенте, серверу отправляются только действия
@Mod.EventBusSubscriber(modid = ParkourCombat.ID, value = Dist.CLIENT)
public class ClientMoves {
    private static boolean jumpWasDown;
    private static int wallRunTicks, dashCooldown, airTicks, slideTicks, slideCooldown;
    private static boolean sneakWasDown, airJumped;

    private static boolean wall(LocalPlayer p, Vec3 dir) {
        return !p.level().noCollision(p, p.getBoundingBox().move(dir.x * 0.45, 0.1, dir.z * 0.45));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;

        boolean jumpDown = mc.options.keyJump.isDown();
        boolean jumpPressed = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;
        if (dashCooldown > 0) dashCooldown--;
        boolean sneakDown = mc.options.keyShift.isDown();
        boolean sneakPressed = sneakDown && !sneakWasDown;
        sneakWasDown = sneakDown;
        if (slideCooldown > 0) slideCooldown--;
        if (p.onGround()) {
            airJumped = false;
            wallRunTicks = 0;
            airTicks = 0;
        } else airTicks++;

        if (mc.screen != null || p.isSpectator() || p.isPassenger()) return;

        while (ClientSetup.PARRY.consumeClick()) Net.send(Net.PARRY);
        while (ClientSetup.THROW.consumeClick()) Net.send(Net.THROW);
        while (ClientSetup.KICK.consumeClick()) Net.send(Net.KICK);
        while (ClientSetup.SPIN.consumeClick()) Net.send(Net.SPIN);

        // подкат: присесть на бегу
        if (sneakPressed && p.onGround() && p.isSprinting() && slideCooldown == 0) {
            slideTicks = 10;
            slideCooldown = 25;
            Net.send(Net.SLIDE);
        }
        if (slideTicks > 0) {
            slideTicks--;
            Vec3 dir = Vec3.directionFromRotation(0, p.getYRot());
            p.setDeltaMovement(dir.x * 0.6, p.getDeltaMovement().y, dir.z * 0.6);
        }

        while (ClientSetup.DASH.consumeClick()) {
            if (dashCooldown > 0) continue;
            dashCooldown = 18;
            Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
            Vec3 left = new Vec3(f.z, 0, -f.x);
            Vec3 dir = f.scale(p.input.forwardImpulse).add(left.scale(p.input.leftImpulse));
            if (dir.lengthSqr() < 0.01) dir = f;
            dir = dir.normalize().scale(1.4);
            p.setDeltaMovement(dir.x, 0.1, dir.z);
            Net.send(Net.DASH);
            if (p.input.forwardImpulse < 0) Net.send(Net.BACKFLIP);
        }

        while (ClientSetup.SLAM.consumeClick()) {
            if (p.onGround() || p.getAbilities().flying) continue;
            p.setDeltaMovement(0, -2.5, 0);
            Net.send(Net.SLAM);
        }

        if (p.getAbilities().flying || p.isInWater() || p.onClimbable()) return;

        Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 left = new Vec3(f.z, 0, -f.x);
        boolean front = wall(p, f);
        boolean sideLeft = wall(p, left);
        boolean sideRight = wall(p, left.scale(-1));
        boolean anyWall = front || sideLeft || sideRight || wall(p, f.scale(-1));
        Vec3 v = p.getDeltaMovement();
        boolean armed = ParkourCombat.isWeapon(p.getMainHandItem());

        // прыжок от воткнутого в стену оружия
        if (jumpPressed && airTicks > 1) {
            boolean nearStuck = !p.level().getEntitiesOfClass(ThrownWeapon.class,
                    p.getBoundingBox().inflate(1.2, 1.5, 1.2), ThrownWeapon::isStuck).isEmpty();
            if (nearStuck) {
                p.setDeltaMovement(v.x + f.x * 0.25, 0.75, v.z + f.z * 0.25);
                wallRunTicks = 0;
                Net.send(Net.WALLJUMP);
                return;
            }
        }

        if (p.onGround()) return;

        // вцепиться оружием в стену
        if (ClientSetup.CLING.isDown() && armed && anyWall) {
            if (jumpPressed) {
                p.setDeltaMovement(f.x * 0.5, 0.6, f.z * 0.5);
                Net.send(Net.WALLJUMP);
            } else {
                double y = v.y < -0.15 ? v.y * 0.6 : -0.03;
                p.setDeltaMovement(v.x * 0.3, y, v.z * 0.3);
                Net.send(Net.CLING);
            }
            return;
        }

        // бег по стене: спринт и вперёд вдоль стены
        if ((sideLeft || sideRight) && !front && p.input.forwardImpulse > 0 && p.isSprinting()
                && airTicks > 3 && wallRunTicks < 30) {
            wallRunTicks++;
            p.setDeltaMovement(v.x, Math.max(v.y, -0.02), v.z);
            if (jumpPressed) {
                Vec3 away = sideLeft ? left.scale(-1) : left;
                p.setDeltaMovement(away.x * 0.5 + f.x * 0.4, 0.55, away.z * 0.5 + f.z * 0.4);
                wallRunTicks = 0;
                Net.send(Net.WALLJUMP);
            } else {
                Anims.tilt(sideLeft ? 8 : -8);
                Net.send(Net.WALLRUN);
            }
            return;
        }

        // забег вверх по стене: держать вперёд и прыжок лицом к стене
        if (front && jumpDown && p.input.forwardImpulse > 0 && airTicks < 14 && airTicks > 4) {
            p.setDeltaMovement(v.x, 0.28, v.z);
            Net.send(Net.WALLJUMP);
            return;
        }

        // двойной прыжок
        if (jumpPressed && !airJumped && !anyWall && airTicks > 3 && !p.isFallFlying()) {
            airJumped = true;
            p.setDeltaMovement(v.x * 1.1, 0.55, v.z * 1.1);
            Net.send(Net.DOUBLEJUMP);
        }
    }
}
