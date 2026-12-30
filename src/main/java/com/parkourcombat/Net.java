package com.parkourcombat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class Net {
    public static final int PARRY = 0, DASH = 1, THROW = 2, CLING = 3, SLAM = 4, WALLJUMP = 5,
            KICK = 6, SPIN = 7, SLIDE = 8, DOUBLEJUMP = 9, WALLRUN = 10, BACKFLIP = 11, UPPERCUT = 12;

    public record Anim(int entity, int id) {}

    public record Action(int id) {}

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ParkourCombat.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.registerMessage(0, Action.class,
                (msg, buf) -> buf.writeByte(msg.id()),
                buf -> new Action(buf.readByte()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        ServerPlayer p = ctx.get().getSender();
                        if (p != null && p.isAlive() && !p.isSpectator()) ServerEvents.handle(p, msg.id());
                    });
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static {
        CHANNEL.registerMessage(1, Anim.class,
                (msg, buf) -> { buf.writeVarInt(msg.entity()); buf.writeByte(msg.id()); },
                buf -> new Anim(buf.readVarInt(), buf.readByte()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> com.parkourcombat.client.Anims.play(msg.entity(), msg.id())));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void anim(ServerPlayer p, int id) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Anim(p.getId(), id));
    }

    public static void send(int id) {
        CHANNEL.sendToServer(new Action(id));
    }
}
