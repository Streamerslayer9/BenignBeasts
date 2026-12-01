package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.EggRarity;
import com.benignbeasts.item.BeastEggItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BenignBeasts.MODID);

    public static final RegistryObject<Item> TREX_SPAWN_EGG = ITEMS.register("trex_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TREX, 0x5B4B32, 0x9AA354, new Item.Properties()));

    public static final RegistryObject<Item> DAKOTARAPTOR_SPAWN_EGG = ITEMS.register("dakotaraptor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DAKOTARAPTOR, 0x7A5C3A, 0xC9A24D, new Item.Properties()));

    /** One egg item per species and rarity, keyed like "trex_egg_rare". */
    public static final Map<String, RegistryObject<Item>> EGGS = new LinkedHashMap<>();

    static {
        for (String species : List.of("trex", "dakotaraptor")) {
            for (EggRarity rarity : EggRarity.values()) {
                String id = species + "_egg_" + rarity.getSerializedName();
                EGGS.put(id, ITEMS.register(id,
                        () -> new BeastEggItem(ModBlocks.BEAST_EGG.get(), new Item.Properties().stacksTo(16), species, rarity)));
            }
        }
    }
}
