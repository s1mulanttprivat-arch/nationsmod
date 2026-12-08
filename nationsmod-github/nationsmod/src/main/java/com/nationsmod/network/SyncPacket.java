package com.nationsmod.network;

import com.nationsmod.client.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> Client: aktueller Stand für das Menü. */
public class SyncPacket {
    public final boolean inNation;
    public final String nationName;
    public final String govName;      // Name des Enums GovernmentType
    public final String leaderName;
    public final boolean isLeader;
    public final List<String> members;
    public final int claims;
    public final long treasury;
    public final String pendingInvite; // Name der einladenden Nation oder ""
    public final String chunkOwner;    // Nation, der der aktuelle Chunk gehört, oder ""
    public final List<String> allNations;
    public final String message;
    public final boolean error;

    public SyncPacket(boolean inNation, String nationName, String govName, String leaderName, boolean isLeader,
                      List<String> members, int claims, long treasury, String pendingInvite, String chunkOwner,
                      List<String> allNations, String message, boolean error) {
        this.inNation = inNation;
        this.nationName = nationName;
        this.govName = govName;
        this.leaderName = leaderName;
        this.isLeader = isLeader;
        this.members = members;
        this.claims = claims;
        this.treasury = treasury;
        this.pendingInvite = pendingInvite;
        this.chunkOwner = chunkOwner;
        this.allNations = allNations;
        this.message = message;
        this.error = error;
    }

    public static void encode(SyncPacket m, FriendlyByteBuf b) {
        b.writeBoolean(m.inNation);
        b.writeUtf(m.nationName);
        b.writeUtf(m.govName);
        b.writeUtf(m.leaderName);
        b.writeBoolean(m.isLeader);
        writeList(b, m.members);
        b.writeVarInt(m.claims);
        b.writeLong(m.treasury);
        b.writeUtf(m.pendingInvite);
        b.writeUtf(m.chunkOwner);
        writeList(b, m.allNations);
        b.writeUtf(m.message, 256);
        b.writeBoolean(m.error);
    }

    public static SyncPacket decode(FriendlyByteBuf b) {
        return new SyncPacket(b.readBoolean(), b.readUtf(), b.readUtf(), b.readUtf(), b.readBoolean(),
                readList(b), b.readVarInt(), b.readLong(), b.readUtf(), b.readUtf(),
                readList(b), b.readUtf(256), b.readBoolean());
    }

    private static void writeList(FriendlyByteBuf b, List<String> l) {
        b.writeVarInt(l.size());
        for (String s : l) b.writeUtf(s);
    }

    private static List<String> readList(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<String> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(b.readUtf());
        return l;
    }

    public static void handle(SyncPacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.onSync(m)));
        c.setPacketHandled(true);
    }
}
