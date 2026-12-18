package com.smokebreak;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SmokeBreak.MODID)
public class SmokeBreak {
    public static final String MODID = "smokebreak";

    public SmokeBreak() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
    }
}
