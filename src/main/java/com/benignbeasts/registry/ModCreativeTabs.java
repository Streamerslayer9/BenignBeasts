package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BenignBeasts.MODID);

    public static final RegistryObject<CreativeModeTab> BENIGN_BEASTS = TABS.register("benignbeasts",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.benignbeasts"))
                    .icon(() -> new ItemStack(ModItems.EGGS.get("trex_egg_epic").get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.TREX_SPAWN_EGG.get());
                        output.accept(ModItems.DAKOTARAPTOR_SPAWN_EGG.get());
                        ModItems.EGGS.values().forEach(egg -> output.accept(egg.get()));
                    })
                    .build());
}
