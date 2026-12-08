package com.nationsmod.network;

import com.nationsmod.NationActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> Server: Der Spieler hat im Menü etwas angeklickt. */
public class ActionPacket {
    public enum Action { REQUEST, CREATE, CLAIM, UNCLAIM, INVITE, JOIN, LEAVE, DISBAND }

    public final Action action;
    public final String arg1;
    public final String arg2;

    public ActionPacket(Action action, String arg1, String arg2) {
        this.action = action;
        this.arg1 = arg1;
        this.arg2 = arg2;
    }

    public static void encode(ActionPacket m, FriendlyByteBuf buf) {
        buf.writeEnum(m.action);
        buf.writeUtf(m.arg1, 64);
        buf.writeUtf(m.arg2, 64);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readEnum(Action.class), buf.readUtf(64), buf.readUtf(64));
    }

    public static void handle(ActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) NationActions.handle(sender, m);
        });
        c.setPacketHandled(true);
    }
}
