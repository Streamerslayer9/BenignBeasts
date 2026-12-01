package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BenignBeasts.MODID);

    public static final RegistryObject<Item> TREX_SPAWN_EGG = ITEMS.register("trex_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TREX, 0x5B4B32, 0x9AA354, new Item.Properties()));

    public static final RegistryObject<Item> DAKOTARAPTOR_SPAWN_EGG = ITEMS.register("dakotaraptor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DAKOTARAPTOR, 0x7A5C3A, 0xC9A24D, new Item.Properties()));
}
