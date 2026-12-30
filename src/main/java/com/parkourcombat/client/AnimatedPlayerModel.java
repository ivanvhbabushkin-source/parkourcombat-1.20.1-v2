package com.parkourcombat.client;

import com.parkourcombat.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

public class AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer> {
    public AnimatedPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    private static void rot(ModelPart part, float x, float y, float z, float k) {
        part.xRot = Mth.lerp(k, part.xRot, x);
        part.yRot = Mth.lerp(k, part.yRot, y);
        part.zRot = Mth.lerp(k, part.zRot, z);
    }

    @Override
    public void setupAnim(AbstractClientPlayer p, float limb, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(p, limb, limbAmount, age, headYaw, headPitch);
        Anims.State s = Anims.get(p.getId());
        if (s != null) {
            float t = Anims.progress(s, Minecraft.getInstance().getFrameTime());
            float k = s.id() == Net.CLING || s.id() == Net.WALLRUN ? 1.0F : Mth.sin(t * Mth.PI);
            switch (s.id()) {
                case Net.PARRY -> {
                    rot(rightArm, -1.6F, -0.8F, 0, k);
                    rot(leftArm, -1.2F, 0.7F, 0, k);
                }
                case Net.THROW -> rot(rightArm, -3.0F + 2.6F * t, 0, 0, 1.0F);
                case Net.DASH -> {
                    rot(rightArm, 1.2F, 0, 0.2F, k);
                    rot(leftArm, 1.2F, 0, -0.2F, k);
                }
                case Net.CLING -> {
                    rot(rightArm, -2.9F, 0, 0, k);
                    rot(leftArm, -2.3F, 0, 0, k);
                    rot(rightLeg, -0.7F, 0, 0, k);
                    rot(leftLeg, 0.2F, 0, 0, k);
                }
                case Net.WALLRUN -> {
                    rot(rightArm, 0, 0, 1.4F, k);
                    rot(leftArm, 0, 0, -1.4F, k);
                }
                case Net.SLAM -> {
                    rot(rightArm, -3.0F + 2.4F * t, 0, 0, 1.0F);
                    rot(leftArm, -3.0F + 2.4F * t, 0, 0, 1.0F);
                }
                case Net.KICK -> {
                    rot(rightLeg, -1.7F, 0, 0, k);
                    rot(leftArm, -0.6F, 0, -0.5F, k);
                }
                case Net.UPPERCUT -> rot(rightArm, 0.6F - 3.6F * t, 0, 0, 1.0F);
                case Net.SPIN -> {
                    rot(rightArm, -1.5F, 1.2F, 0, k);
                    rot(leftArm, 0, 0, -1.4F, k);
                }
                case Net.SLIDE -> {
                    rot(rightLeg, -1.4F, 0.1F, 0, k);
                    rot(leftLeg, -0.9F, -0.1F, 0, k);
                    rot(leftArm, 0.8F, 0, -0.6F, k);
                }
                default -> {
                    rot(rightLeg, -1.5F, 0, 0, k);
                    rot(leftLeg, -1.5F, 0, 0, k);
                    rot(rightArm, -1.0F, 0, 0.3F, k);
                    rot(leftArm, -1.0F, 0, -0.3F, k);
                }
            }
        }
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        rightPants.copyFrom(rightLeg);
        leftPants.copyFrom(leftLeg);
    }
}
