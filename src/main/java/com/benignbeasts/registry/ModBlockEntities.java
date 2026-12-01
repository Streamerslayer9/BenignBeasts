package com.benignbeasts.registry;

import com.benignbeasts.BenignBeasts;
import com.benignbeasts.block.BeastEggBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BenignBeasts.MODID);

    public static final RegistryObject<BlockEntityType<BeastEggBlockEntity>> BEAST_EGG = BLOCK_ENTITIES.register("beast_egg",
            () -> BlockEntityType.Builder.of(BeastEggBlockEntity::new, ModBlocks.BEAST_EGG.get()).build(null));
}
