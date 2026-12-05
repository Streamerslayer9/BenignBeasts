package com.benignbeasts.client;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.entity.BeastSpecies;
import com.benignbeasts.registry.ModBlockEntities;
import com.benignbeasts.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BenignBeasts.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TREX.get(), ctx -> new BeastRenderer<>(ctx, BeastSpecies.TREX));
        event.registerEntityRenderer(ModEntities.DAKOTARAPTOR.get(), ctx -> new BeastRenderer<>(ctx, BeastSpecies.DAKOTARAPTOR));
        event.registerBlockEntityRenderer(ModBlockEntities.BEAST_EGG.get(), ctx -> new BeastEggRenderer());
    }
}
