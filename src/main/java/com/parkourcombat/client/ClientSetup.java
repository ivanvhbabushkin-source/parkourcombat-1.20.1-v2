package com.parkourcombat.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.parkourcombat.ParkourCombat;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ParkourCombat.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping PARRY = key("parry", GLFW.GLFW_KEY_R);
    public static final KeyMapping DASH = key("dash", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping THROW = key("throw", GLFW.GLFW_KEY_G);
    public static final KeyMapping CLING = key("cling", GLFW.GLFW_KEY_C);
    public static final KeyMapping SLAM = key("slam", GLFW.GLFW_KEY_X);

    public static final KeyMapping KICK = key("kick", GLFW.GLFW_KEY_V);
    public static final KeyMapping SPIN = key("spin", GLFW.GLFW_KEY_Z);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.parkourcombat." + name, InputConstants.Type.KEYSYM, code, "key.categories.parkourcombat");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(PARRY);
        e.register(DASH);
        e.register(THROW);
        e.register(CLING);
        e.register(SLAM);
        e.register(KICK);
        e.register(SPIN);
    }

    // подменяем модель игрока на анимированную (поле ищется по типу, без имён из обфускации)
    @SubscribeEvent
    public static void models(EntityRenderersEvent.AddLayers e) {
        for (String skin : new String[]{"default", "slim"}) {
            Object renderer = e.getSkin(skin);
            if (renderer == null) continue;
            boolean slim = skin.equals("slim");
            AnimatedPlayerModel model = new AnimatedPlayerModel(net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(
                    slim ? net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM : net.minecraft.client.model.geom.ModelLayers.PLAYER), slim);
            for (java.lang.reflect.Field f : net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredFields()) {
                if (!net.minecraft.client.model.EntityModel.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    f.set(renderer, model);
                } catch (IllegalAccessException ex) {
                    throw new RuntimeException(ex);
                }
            }
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ParkourCombat.THROWN.get(), ThrownWeaponRenderer::new);
    }
}
