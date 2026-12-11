package com.emeraldwill.net;

import com.emeraldwill.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the numbers the ring HUD displays. */
public class SyncPacket {
    private final boolean active;
    private final float will;
    private final float charge;
    private final int selected;
    private final boolean flying;

    public SyncPacket(boolean active, float will, float charge, int selected, boolean flying) {
        this.active = active;
        this.will = will;
        this.charge = charge;
        this.selected = selected;
        this.flying = flying;
    }

    public static void encode(SyncPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.active);
        buf.writeFloat(p.will);
        buf.writeFloat(p.charge);
        buf.writeVarInt(p.selected);
        buf.writeBoolean(p.flying);
    }

    public static SyncPacket decode(FriendlyByteBuf buf) {
        return new SyncPacket(buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(SyncPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientState.set(p.active, p.will, p.charge, p.selected, p.flying));
        ctx.get().setPacketHandled(true);
    }
}
