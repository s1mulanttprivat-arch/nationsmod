package com.nationsmod;

import com.mojang.authlib.GameProfile;
import com.nationsmod.network.ActionPacket;
import com.nationsmod.network.NationNetwork;
import com.nationsmod.network.SyncPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Die ganze Spiellogik läuft hier auf dem Server. Das Menü schickt nur Wünsche. */
public class NationActions {
    public static final long CLAIM_COST = 50;

    private record Result(String msg, boolean error) {
        static Result ok(String m) { return new Result(m, false); }
        static Result fail(String m) { return new Result(m, true); }
    }

    public static void handle(ServerPlayer p, ActionPacket pk) {
        NationManager mgr = NationManager.get(p.getServer());
        Result r = switch (pk.action) {
            case REQUEST -> Result.ok("");
            case CREATE -> create(p, mgr, pk.arg1.trim(), pk.arg2);
            case CLAIM -> claim(p, mgr);
            case UNCLAIM -> unclaim(p, mgr);
            case INVITE -> invite(p, mgr, pk.arg1.trim());
            case JOIN -> join(p, mgr);
            case LEAVE -> leave(p, mgr);
            case DISBAND -> disband(p, mgr);
        };
        send(p, mgr, r);
    }

    private static Result create(ServerPlayer p, NationManager mgr, String name, String govId) {
        GovernmentType gov = GovernmentType.fromId(govId);
        if (gov == null) return Result.fail("Unbekannte Staatsform.");
        if (name.length() < 3 || name.length() > 32) return Result.fail("Der Name muss 3 bis 32 Zeichen lang sein.");
        if (mgr.getByPlayer(p.getUUID()) != null) return Result.fail("Du bist schon in einer Nation.");
        if (mgr.getByName(name) != null) return Result.fail("Diese Nation gibt es schon.");

        Nation n = mgr.create(name, gov, p.getUUID());
        p.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("§6" + p.getName().getString() + " hat die Nation §e" + n.name
                        + "§6 gegründet (" + gov.displayName + ")."), false);
        return Result.ok("Du bist jetzt " + gov.leaderTitle + " von " + n.name + "!");
    }

    private static Result claim(ServerPlayer p, NationManager mgr) {
        Nation n = mgr.getByPlayer(p.getUUID());
        if (n == null) return Result.fail("Du bist in keiner Nation.");
        if (!n.leader.equals(p.getUUID())) return Result.fail("Nur der Regierungschef darf Land beanspruchen.");
        long chunk = new ChunkPos(p.blockPosition()).toLong();
        Nation owner = mgr.getClaimOwner(chunk);
        if (owner != null) return Result.fail("Dieser Chunk gehört schon " + owner.name + ".");
        if (n.treasury < CLAIM_COST) return Result.fail("Zu wenig Geld (" + CLAIM_COST + " nötig).");
        n.treasury -= CLAIM_COST;
        n.claims.add(chunk);
        mgr.setDirty();
        return Result.ok("Chunk beansprucht.");
    }

    private static Result unclaim(ServerPlayer p, NationManager mgr) {
        Nation n = mgr.getByPlayer(p.getUUID());
        if (n == null) return Result.fail("Du bist in keiner Nation.");
        if (!n.leader.equals(p.getUUID())) return Result.fail("Nur der Regierungschef darf Land freigeben.");
        if (!n.claims.remove(new ChunkPos(p.blockPosition()).toLong()))
            return Result.fail("Dieser Chunk gehört nicht deiner Nation.");
        mgr.setDirty();
        return Result.ok("Chunk freigegeben.");
    }

    private static Result invite(ServerPlayer p, NationManager mgr, String targetName) {
        Nation n = mgr.getByPlayer(p.getUUID());
        if (n == null) return Result.fail("Du bist in keiner Nation.");
        if (!n.leader.equals(p.getUUID())) return Result.fail("Nur der Regierungschef darf einladen.");
        ServerPlayer target = p.getServer().getPlayerList().getPlayerByName(targetName);
        if (target == null) return Result.fail("Spieler nicht online.");
        if (mgr.getByPlayer(target.getUUID()) != null) return Result.fail("Der Spieler ist schon in einer Nation.");

        mgr.invite(target.getUUID(), n);
        target.sendSystemMessage(Component.literal("§6Du wurdest in die Nation §e" + n.name + "§6 eingeladen. Drücke K."));
        send(target, mgr, Result.ok("Du wurdest zu " + n.name + " eingeladen."));
        return Result.ok("Einladung an " + target.getName().getString() + " gesendet.");
    }

    private static Result join(ServerPlayer p, NationManager mgr) {
        if (mgr.getByPlayer(p.getUUID()) != null) return Result.fail("Du bist schon in einer Nation.");
        Nation n = mgr.consumeInvite(p.getUUID());
        if (n == null) return Result.fail("Du hast keine Einladung.");
        n.members.add(p.getUUID());
        mgr.setDirty();
        return Result.ok("Willkommen in " + n.name + "!");
    }

    private static Result leave(ServerPlayer p, NationManager mgr) {
        Nation n = mgr.getByPlayer(p.getUUID());
        if (n == null) return Result.fail("Du bist in keiner Nation.");
        mgr.leave(n, p.getUUID());
        return Result.ok("Du hast " + n.name + " verlassen.");
    }

    private static Result disband(ServerPlayer p, NationManager mgr) {
        Nation n = mgr.getByPlayer(p.getUUID());
        if (n == null) return Result.fail("Du bist in keiner Nation.");
        if (!n.leader.equals(p.getUUID())) return Result.fail("Nur der Regierungschef darf die Nation auflösen.");
        mgr.disband(n);
        return Result.ok("Die Nation " + n.name + " wurde aufgelöst.");
    }

    // ---------- Sync zum Client ----------

    private static String playerName(MinecraftServer server, UUID id) {
        return server.getProfileCache().get(id).map(GameProfile::getName).orElse("Unbekannt");
    }

    private static void send(ServerPlayer p, NationManager mgr, Result r) {
        MinecraftServer server = p.getServer();
        Nation n = mgr.getByPlayer(p.getUUID());

        List<String> all = new ArrayList<>();
        for (Nation x : mgr.all()) {
            all.add(x.name + " (" + x.government.displayName + ", " + x.members.size() + ")");
        }
        List<String> members = new ArrayList<>();
        if (n != null) for (UUID u : n.members) members.add(playerName(server, u));

        Nation invite = mgr.peekInvite(p.getUUID());
        Nation owner = mgr.getClaimOwner(new ChunkPos(p.blockPosition()).toLong());

        SyncPacket s = new SyncPacket(
                n != null,
                n == null ? "" : n.name,
                n == null ? GovernmentType.REPUBLIC.name() : n.government.name(),
                n == null ? "" : playerName(server, n.leader),
                n != null && n.leader.equals(p.getUUID()),
                members,
                n == null ? 0 : n.claims.size(),
                n == null ? 0 : n.treasury,
                invite == null ? "" : invite.name,
                owner == null ? "" : owner.name,
                all, r.msg(), r.error());
        NationNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), s);
    }
}
