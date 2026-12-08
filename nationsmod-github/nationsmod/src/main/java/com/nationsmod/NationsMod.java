package com.nationsmod;

import com.nationsmod.network.NationNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(NationsMod.MODID)
public class NationsMod {
    public static final String MODID = "nationsmod";

    public NationsMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(NationNetwork::register);
    }
}
