package com.nationsmod;

import java.util.Arrays;
import java.util.List;

public enum GovernmentType {
    REPUBLIC("republic", "Präsident", "Präsidialrepublik"),
    PARLIAMENTARY("parliament", "Bundeskanzler", "Parlamentarische Demokratie"),
    MONARCHY("monarchy", "König", "Monarchie"),
    DICTATORSHIP("dictatorship", "Diktator", "Diktatur");

    public final String id;
    public final String leaderTitle;
    public final String displayName;

    GovernmentType(String id, String leaderTitle, String displayName) {
        this.id = id;
        this.leaderTitle = leaderTitle;
        this.displayName = displayName;
    }

    public static GovernmentType fromId(String id) {
        for (GovernmentType g : values()) {
            if (g.id.equalsIgnoreCase(id)) return g;
        }
        return null;
    }

    public static List<String> ids() {
        return Arrays.stream(values()).map(g -> g.id).toList();
    }
}
