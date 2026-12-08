package com.nationsmod.client;

import com.nationsmod.NationsMod;
import com.nationsmod.network.ActionPacket;
import com.nationsmod.network.NationNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NationsMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (ClientModEvents.OPEN_KEY.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null) {
                ClientNationData.data = null;
                mc.setScreen(new NationScreen());
                NationNetwork.CHANNEL.sendToServer(new ActionPacket(ActionPacket.Action.REQUEST, "", ""));
            }
        }
    }
}
