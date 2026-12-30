package com.parkourcombat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.parkourcombat.ThrownWeapon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

public class ThrownWeaponRenderer extends EntityRenderer<ThrownWeapon> {
    private final ItemRenderer items;

    public ThrownWeaponRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(ThrownWeapon w, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, w.yRotO, w.getYRot()) - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, w.xRotO, w.getXRot()) - 45.0F));
        items.renderStatic(w.weapon(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffer, w.level(), w.getId());
        pose.popPose();
        super.render(w, yaw, partial, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownWeapon w) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
