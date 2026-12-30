package com.parkourcombat;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ParkourCombat.ID)
public class ParkourCombat {
    public static final String ID = "parkourcombat";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    public static final RegistryObject<EntityType<ThrownWeapon>> THROWN = ENTITIES.register("thrown_weapon",
            () -> EntityType.Builder.<ThrownWeapon>of(ThrownWeapon::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build("thrown_weapon"));

    public static final DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final RegistryObject<net.minecraft.world.item.Item> GRAPPLE = ITEMS.register("grapple", () -> new MoveItem(MoveItem.Kind.GRAPPLE));
    public static final RegistryObject<net.minecraft.world.item.Item> WIND_ORB = ITEMS.register("wind_orb", () -> new MoveItem(MoveItem.Kind.ORB));
    public static final RegistryObject<net.minecraft.world.item.Item> SMOKE_BOMB = ITEMS.register("smoke_bomb", () -> new MoveItem(MoveItem.Kind.SMOKE));
    public static final RegistryObject<net.minecraft.world.item.Item> HIDDEN_BLADE = ITEMS.register("hidden_blade",
            () -> new SwordItem(net.minecraft.world.item.Tiers.IRON, 2, -1.4F, new net.minecraft.world.item.Item.Properties()));

    public ParkourCombat() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.COMBAT) {
                e.accept(GRAPPLE.get());
                e.accept(WIND_ORB.get());
                e.accept(SMOKE_BOMB.get());
                e.accept(HIDDEN_BLADE.get());
            }
        });
        Net.register();
    }

    public static boolean isWeapon(ItemStack s) {
        return s.getItem() instanceof SwordItem || s.getItem() instanceof DiggerItem
                || s.getItem() instanceof TridentItem;
    }
}
