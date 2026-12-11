package com.emeraldwill.net;

import com.emeraldwill.EmeraldWill;
import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.logic.RingLogic;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;

    private Net() {}

    public static void register() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(EmeraldWill.MODID, "main"),
                () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        int id = 0;
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CHANNEL.registerMessage(id++, ActionPacket.class, ActionPacket::encode, ActionPacket::decode, ActionPacket::handle);
    }

    /** Tells a player's client what its HUD needs to show. */
    public static void sync(ServerPlayer p) {
        if (CHANNEL == null) {
            return;
        }
        LanternData d = LanternCaps.get(p);
        boolean active = d.lantern && RingLogic.hasRing(p);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new SyncPacket(active, d.will, d.charge, d.selected, d.flying));
    }
}
