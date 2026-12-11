package com.emeraldwill.net;

import com.emeraldwill.logic.RingLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: a key press (cycle construct, toggle flight, shape the construct). */
public class ActionPacket {
    private final int action;

    public ActionPacket(int action) {
        this.action = action;
    }

    public static void encode(ActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readVarInt());
    }

    public static void handle(ActionPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) {
                RingLogic.handleAction(sender, p.action);
            }
        });
        c.setPacketHandled(true);
    }
}
