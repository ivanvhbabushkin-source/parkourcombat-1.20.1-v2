package com.parkourcombat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.parkourcombat.Net;
import com.parkourcombat.ParkourCombat;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ParkourCombat.ID, value = Dist.CLIENT)
public class Anims {
    public record State(int id, long start, long end) {}

    private static final Map<Integer, State> ACTIVE = new HashMap<>();
    private static long time;
    private static float roll, rollTarget;

    private static int length(int id) {
        return switch (id) {
            case Net.CLING, Net.WALLRUN -> 4;
            case Net.SLIDE, Net.BACKFLIP, Net.DOUBLEJUMP, Net.SPIN -> 12;
            default -> 9;
        };
    }

    public static void play(int entity, int id) {
        State old = ACTIVE.get(entity);
        long start = old != null && old.id() == id && old.end() >= time ? old.start() : time;
        ACTIVE.put(entity, new State(id, start, time + length(id)));
    }

    public static State get(int entity) {
        State s = ACTIVE.get(entity);
        return s == null || s.end() <= time ? null : s;
    }

    public static float progress(State s, float partial) {
        return Mth.clamp((time - s.start() + partial) / length(s.id()), 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        time++;
        roll += (rollTarget - roll) * 0.3F;
        rollTarget = 0;
        if (Minecraft.getInstance().level == null) ACTIVE.clear();
    }

    static void tilt(float degrees) { rollTarget = degrees; }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        e.setRoll(e.getRoll() + roll);
    }

    // анимации от первого лица
    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        Player p = Minecraft.getInstance().player;
        if (p == null || e.getHand() != InteractionHand.MAIN_HAND) return;
        State s = get(p.getId());
        if (s == null) return;
        float t = progress(s, e.getPartialTick());
        float k = Mth.sin(t * Mth.PI);
        PoseStack pose = e.getPoseStack();
        switch (s.id()) {
            case Net.PARRY -> {
                pose.translate(-0.45 * k, 0.15 * k, -0.1 * k);
                pose.mulPose(Axis.ZP.rotationDegrees(65 * k));
            }
            case Net.THROW -> {
                pose.translate(0, 0.2 * k, -0.7 * t);
                pose.mulPose(Axis.XP.rotationDegrees(-70 * k));
            }
            case Net.DASH -> pose.translate(0.15 * k, -0.15 * k, 0.3 * k);
            case Net.CLING -> {
                pose.translate(-0.35, 0.25, -0.2);
                pose.mulPose(Axis.XP.rotationDegrees(-55));
            }
            case Net.WALLRUN -> pose.translate(0.1, -0.1 + 0.05 * Mth.sin(time + e.getPartialTick()), 0);
            case Net.SLAM -> {
                pose.translate(-0.3 * k, 0.3 * k, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-100 * k));
            }
            case Net.KICK -> pose.translate(0.2 * k, -0.4 * k, 0.1 * k);
            case Net.UPPERCUT -> {
                pose.translate(-0.3 * k, -0.4 + 0.9 * t, -0.3 * k);
                pose.mulPose(Axis.XP.rotationDegrees(50 * k));
            }
            case Net.SPIN -> {
                pose.translate(0.8 - 1.8 * t, 0.05, -0.3 * k);
                pose.mulPose(Axis.ZP.rotationDegrees(90 * k));
            }
            case Net.SLIDE -> pose.mulPose(Axis.ZP.rotationDegrees(-25 * k));
            default -> pose.translate(0, -0.25 * k, 0);
        }
    }

    // сальто, вращение и наклоны всего тела от третьего лица
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderPlayerEvent.Pre e) {
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        State s = get(e.getEntity().getId());
        if (s == null) return;
        float t = progress(s, e.getPartialTick());
        float yaw = Mth.rotLerp(e.getPartialTick(), e.getEntity().yBodyRotO, e.getEntity().yBodyRot);
        pose.translate(0, 0.9, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        switch (s.id()) {
            case Net.DOUBLEJUMP, Net.WALLJUMP -> pose.mulPose(Axis.XP.rotationDegrees(-360 * t));
            case Net.BACKFLIP -> pose.mulPose(Axis.XP.rotationDegrees(360 * t));
            case Net.SPIN -> pose.mulPose(Axis.YP.rotationDegrees(360 * t));
            case Net.DASH -> pose.mulPose(Axis.XP.rotationDegrees(-30 * Mth.sin(t * Mth.PI)));
            case Net.SLIDE -> {
                pose.translate(0, -0.45 * Mth.sin(t * Mth.PI), 0);
                pose.mulPose(Axis.XP.rotationDegrees(65 * Mth.sin(t * Mth.PI)));
            }
            default -> {}
        }
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 180));
        pose.translate(0, -0.9, 0);
    }

    @SubscribeEvent
    public static void after(RenderPlayerEvent.Post e) {
        e.getPoseStack().popPose();
    }
}
