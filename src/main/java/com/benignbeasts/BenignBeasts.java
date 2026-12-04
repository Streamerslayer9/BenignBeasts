package com.benignbeasts;

import com.benignbeasts.registry.ModBlockEntities;
import com.benignbeasts.registry.ModBlocks;
import com.benignbeasts.registry.ModCreativeTabs;
import com.benignbeasts.registry.ModEntities;
import com.benignbeasts.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BenignBeasts.MODID)
public class BenignBeasts {
    public static final String MODID = "benignbeasts";

    public BenignBeasts() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITY_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        // Mod-bus events (attributes, spawn rules, creative tab, renderers) live in
        // ModEvents / ClientEvents and register themselves via @Mod.EventBusSubscriber.
    }
}
