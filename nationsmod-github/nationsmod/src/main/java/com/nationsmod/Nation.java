package com.nationsmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Nation {
    public final UUID id;
    public String name;
    public GovernmentType government;
    public UUID leader;
    public long treasury = 1000;
    public final Set<UUID> members = new HashSet<>();
    public final Set<Long> claims = new HashSet<>();

    public Nation(UUID id, String name, GovernmentType government, UUID leader) {
        this.id = id;
        this.name = name;
        this.government = government;
        this.leader = leader;
        this.members.add(leader);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("id", id);
        t.putString("name", name);
        t.putString("gov", government.name());
        t.putUUID("leader", leader);
        t.putLong("treasury", treasury);
        ListTag m = new ListTag();
        for (UUID u : members) {
            CompoundTag c = new CompoundTag();
            c.putUUID("u", u);
            m.add(c);
        }
        t.put("members", m);
        t.putLongArray("claims", claims.stream().mapToLong(Long::longValue).toArray());
        return t;
    }

    public static Nation load(CompoundTag t) {
        Nation n = new Nation(t.getUUID("id"), t.getString("name"),
                GovernmentType.valueOf(t.getString("gov")), t.getUUID("leader"));
        n.treasury = t.getLong("treasury");
        n.members.clear();
        ListTag m = t.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < m.size(); i++) {
            n.members.add(m.getCompound(i).getUUID("u"));
        }
        for (long l : t.getLongArray("claims")) n.claims.add(l);
        return n;
    }
}
