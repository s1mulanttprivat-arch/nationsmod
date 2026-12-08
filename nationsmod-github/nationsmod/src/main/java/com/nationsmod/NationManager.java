package com.nationsmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class NationManager extends SavedData {
    private static final String DATA_NAME = "nationsmod_nations";

    private final Map<UUID, Nation> nations = new LinkedHashMap<>();
    /** Offene Einladungen: Spieler-UUID -> Nations-UUID (nur im Speicher). */
    private final Map<UUID, UUID> invites = new HashMap<>();

    public static NationManager get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(NationManager::load, NationManager::new, DATA_NAME);
    }

    public static NationManager load(CompoundTag tag) {
        NationManager mgr = new NationManager();
        ListTag list = tag.getList("nations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Nation n = Nation.load(list.getCompound(i));
            mgr.nations.put(n.id, n);
        }
        return mgr;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Nation n : nations.values()) list.add(n.save());
        tag.put("nations", list);
        return tag;
    }

    public Collection<Nation> all() { return nations.values(); }

    public Nation getByPlayer(UUID player) {
        for (Nation n : nations.values()) if (n.members.contains(player)) return n;
        return null;
    }

    public Nation getByName(String name) {
        for (Nation n : nations.values()) if (n.name.equalsIgnoreCase(name)) return n;
        return null;
    }

    public Nation getClaimOwner(long chunk) {
        for (Nation n : nations.values()) if (n.claims.contains(chunk)) return n;
        return null;
    }

    public Nation create(String name, GovernmentType gov, UUID leader) {
        Nation n = new Nation(UUID.randomUUID(), name, gov, leader);
        nations.put(n.id, n);
        setDirty();
        return n;
    }

    public void disband(Nation n) {
        nations.remove(n.id);
        invites.values().removeIf(id -> id.equals(n.id));
        setDirty();
    }

    /** Spieler verlässt die Nation. Verlässt der Anführer sie, geht die Führung an das nächste Mitglied. */
    public void leave(Nation n, UUID player) {
        n.members.remove(player);
        if (n.members.isEmpty()) {
            disband(n);
            return;
        }
        if (n.leader.equals(player)) n.leader = n.members.iterator().next();
        setDirty();
    }

    public void invite(UUID player, Nation n) { invites.put(player, n.id); }

    public Nation peekInvite(UUID player) {
        UUID id = invites.get(player);
        return id == null ? null : nations.get(id);
    }

    public Nation consumeInvite(UUID player) {
        UUID id = invites.remove(player);
        return id == null ? null : nations.get(id);
    }
}
