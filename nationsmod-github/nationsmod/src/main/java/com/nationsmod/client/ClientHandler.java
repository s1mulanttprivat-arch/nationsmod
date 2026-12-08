package com.nationsmod.client;

import com.nationsmod.network.SyncPacket;
import net.minecraft.client.Minecraft;

public class ClientHandler {
    public static void onSync(SyncPacket m) {
        ClientNationData.data = m;
        if (Minecraft.getInstance().screen instanceof NationScreen s) s.refresh();
    }
}
